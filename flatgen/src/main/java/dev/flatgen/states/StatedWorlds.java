package dev.flatgen.states;

import dev.flatgen.Flatgen;
import dev.flatgen.mc.ClientTasks;
import dev.flatgen.mc.DataPacks;
import dev.flatgen.mc.BlockStates;
import dev.flatgen.mc.FlatSettings;
import dev.flatgen.mc.Screens;
import dev.flatgen.mc.StateBiomes;
import dev.flatgen.mc.WorldCreation;
import dev.flatgen.options.InstalledOptions;
import dev.flatgen.options.PresetAtDone;
import dev.flatgen.options.rules.WorldOption;
import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Preset;
import dev.flatgen.states.rules.BiomeCopy;
import dev.flatgen.states.rules.StatePack;
import dev.flatgen.states.rules.StatedPresets;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;

/**
 * Stated layers (F34) and flat dimensions in place of another pack's (F22) on the Create World screen: Done gives the
 * world the data pack that keeps them, has the game reload its data packs, and applies the preset as the world keeps it
 * once the pack is in; reopening the editor reads stated layers back from the pack's copies. Should the pack go, as the
 * Data Packs screen can take it out, a preset with stated layers applies again with its blocks as they are by default.
 */
public final class StatedWorlds {
    /** Each screen's preset waiting for the world's data packs to be as it needs. */
    private static final Map<CreateWorldScreen, Applied> WAITING = new WeakHashMap<>();
    /** Each screen's preset whose stated layers the world keeps with Flatgen's pack. */
    private static final Map<CreateWorldScreen, Applied> KEPT = new WeakHashMap<>();
    /** What to do on each screen once the world keeps the preset last applied, as creating the world (F36). */
    private static final Map<CreateWorldScreen, Consumer<CreateWorldScreen>> SETTLED = new WeakHashMap<>();
    /** The screens taking Flatgen's pack out, until the world's data packs come back without it. */
    private static final Set<CreateWorldScreen> REMOVING = Collections.newSetFromMap(new WeakHashMap<>());
    /** The pack that only overrides dimensions each screen has asked for, until the world has it. */
    private static final Map<CreateWorldScreen, String> FITTING = new WeakHashMap<>();
    /** The screens listened to, each once. */
    private static final Set<CreateWorldScreen> FOLLOWED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final String LEFT_OUT = "The game did not take Flatgen's world data pack";
    private static final String KEPT_IN = "The game kept Flatgen's world data pack";

    private StatedWorlds() {
    }

    /**
     * A preset applied to the world on a screen.
     *
     * @param pack      the id required for stated layers or overridden dimensions, empty to remove Flatgen's pack
     * @param preset    the preset as the player made it
     * @param installed the world options installed
     */
    private record Applied(Optional<String> pack, Preset preset, List<WorldOption> installed) {
    }

    /** Whether this world already keeps its own layers in this dimension over another pack's, by Flatgen's pack. */
    public static boolean overrides(WorldCreationContext context, Dimension dimension) {
        return WorldPack.in(context).filter(pack -> StatePack.overrides(pack, dimension)).isPresent();
    }

    /**
     * Applies the preset and, once the game has loaded any pack needed for block states or overridden dimensions, runs
     * {@code then}. A failed reload never starts the world.
     *
     * @param overworld whether the preset's layers win over another pack's Overworld
     * @return whether the game takes care of showing the Create World screen during a reload
     */
    public static boolean apply(CreateWorldScreen screen, Preset given, HolderLookup.Provider registries,
            List<WorldOption> installed, boolean overworld, Consumer<CreateWorldScreen> then) {
        forget(screen);
        SETTLED.put(screen, then);
        Preset preset = StatedPresets.kept(given, BlockStates::properties);
        PresetAtDone.apply(screen, preset, registries, installed);
        WorldCreationContext context = WorldCreation.context(screen);
        Set<Dimension> overridden = StatedPresets.overridden(preset, overworld, dimension ->
                WorldCreation.packDecides(context, dimension) || overrides(context, dimension));
        if (!preset.hasStates() && overridden.isEmpty()) {
            Applied plain = new Applied(Optional.empty(), preset, installed);
            if (isIn(context, plain)) {
                settle(screen);
                return false;
            }
            return await(screen, plain, () -> removePack(screen));
        }
        StatePack.Folder pack = StatePack.of(DataPacks.packFormats(), StateBiomes.parts(preset, registries),
                overridden);
        Applied applied = new Applied(Optional.of(pack.id()), preset, installed);
        if (isIn(context, applied)) {
            Optional<Dimension> losing = losing(context, pack.id());
            if (losing.isPresent()) {
                return await(screen, applied, () -> WorldPack.prioritize(screen, pack.id(),
                        () -> blocked(screen, losing.get())));
            }
            keep(screen, applied, registries);
            return false;
        }
        return await(screen, applied, () -> WorldPack.add(screen, pack, () -> failed(screen, LEFT_OUT)));
    }

    /**
     * The screen left a world type Flatgen edits: as {@link PresetAtDone#withdraw}, and Flatgen's pack out of the
     * world's data packs, which a world of another type has no use for.
     */
    public static void withdraw(CreateWorldScreen screen, List<WorldOption> installed) {
        PresetAtDone.withdraw(screen, installed);
        forget(screen);
        if (WorldPack.in(WorldCreation.context(screen)).isPresent()) {
            removePack(screen);
        }
    }

    /**
     * A screen has opened: a Create World screen whose world already has Flatgen's pack, as one re-creating such a
     * world does, is followed, so that the pack goes once nothing needs it and, should the pack of stated layers go,
     * its preset applies with its blocks as they are by default.
     */
    public static void screenOpened(Screen screen) {
        if (!(screen instanceof CreateWorldScreen createWorld) || FOLLOWED.contains(createWorld)) {
            return;
        }
        WorldCreationContext context = WorldCreation.context(createWorld);
        if (WorldPack.in(context).isPresent()) {
            followOnce(createWorld);
        }
        WorldPack.in(context).map(pack -> new Applied(Optional.of(pack),
                read(FlatSettings.toPreset(context), context.worldgenLoadContext()), InstalledOptions.load()))
                .filter(applied -> applied.preset().hasStates())
                .ifPresent(applied -> keepFollowing(createWorld, applied));
    }

    /** The preset the world's settings stand for, its stated layers read back from the copies the world holds. */
    public static Preset read(Preset world, HolderLookup.Provider registries) {
        Map<Dimension, BiomeCopy.ReadBack> readBacks = new EnumMap<>(Dimension.class);
        for (Dimension dimension : Dimension.values()) {
            world.stack(dimension).flatMap(stack -> StateBiomes.readBack(registries, stack.biome()))
                    .ifPresent(read -> readBacks.put(dimension, read));
        }
        return StatedPresets.restored(world, readBacks);
    }

    /** Does what waits for the world to keep the preset, after the screen's listeners have been told. */
    private static void settle(CreateWorldScreen screen) {
        Optional.ofNullable(SETTLED.remove(screen)).ifPresent(action -> ClientTasks.later(() -> action.accept(screen)));
    }

    /**
     * Takes Flatgen's pack out of the world's data packs, once while a removal is under way, as leaving Superflat and
     * the world leaving its copies may both ask in the same change. Following the screen tells when it is done.
     */
    private static void removePack(CreateWorldScreen screen) {
        followOnce(screen);
        if (REMOVING.add(screen)) {
            WorldPack.remove(screen, () -> removalFailed(screen));
        }
    }

    private static void removalFailed(CreateWorldScreen screen) {
        REMOVING.remove(screen);
        failed(screen, KEPT_IN);
    }

    /** Waits for the screen's data packs, which this starts the game taking again. */
    private static boolean await(CreateWorldScreen screen, Applied applied, Runnable reload) {
        WAITING.put(screen, applied);
        followOnce(screen);
        reload.run();
        return true;
    }

    /** Keeps the preset the world already keeps, following the screen for Flatgen's pack going. */
    private static void keepFollowing(CreateWorldScreen screen, Applied applied) {
        KEPT.put(screen, applied);
        followOnce(screen);
    }

    /** Forgets the screen's applied preset, which another one or another world type replaces. */
    private static void forget(CreateWorldScreen screen) {
        WAITING.remove(screen);
        KEPT.remove(screen);
        SETTLED.remove(screen);
        FITTING.remove(screen);
    }

    private static void followOnce(CreateWorldScreen screen) {
        if (FOLLOWED.add(screen)) {
            WorldCreation.listen(screen, context -> follow(screen, context));
        }
    }

    /**
     * Applies the waiting preset once the world's data packs are as it needs, and a kept one with its blocks as they
     * are by default once Flatgen's pack is gone, as the world then has no copy of the biome; fits the pack to the
     * world once that no longer stands on its copies, as after the game's editor, or a dimension the pack overrides is
     * no longer flat, as after another world type. Each after the screen's listeners have been told, as applying may
     * add one.
     */
    private static void follow(CreateWorldScreen screen, WorldCreationContext context) {
        if (WorldPack.in(context).isEmpty()) {
            REMOVING.remove(screen);
        }
        if (FITTING.containsKey(screen) && WorldPack.has(context, FITTING.get(screen))) {
            FITTING.remove(screen);
        }
        Applied waiting = WAITING.get(screen);
        if (waiting != null && isIn(context, waiting)) {
            WAITING.remove(screen);
            ClientTasks.later(() -> keep(screen, waiting, WorldCreation.context(screen).worldgenLoadContext()));
            return;
        }
        Applied kept = KEPT.get(screen);
        if (kept != null && !isIn(context, kept)) {
            KEPT.remove(screen);
            ClientTasks.later(() -> packGone(screen, kept));
        } else if (kept != null && !onCopies(context)) {
            KEPT.remove(screen);
            ClientTasks.later(() -> fitPack(screen));
        } else if (kept == null && waiting == null && !overridden(context, false).isEmpty()) {
            ClientTasks.later(() -> fitPack(screen));
        }
    }

    /** The dimensions Flatgen's pack overrides that are flat on the screen, or those that no longer are. */
    private static List<Dimension> overridden(WorldCreationContext context, boolean flat) {
        return Arrays.stream(Dimension.values()).filter(dimension -> overrides(context, dimension)
                && WorldCreation.flatSettings(context, dimension).isPresent() == flat).toList();
    }

    /**
     * Has Flatgen's pack do no more than override the dimensions still flat, or takes it out when none is; not while a
     * preset waits for its own pack or is kept with it, as the game may tell of a reload twice. The same pack is asked
     * for once, until the next Done or world type.
     */
    private static void fitPack(CreateWorldScreen screen) {
        WorldCreationContext context = WorldCreation.context(screen);
        if (WAITING.containsKey(screen) || KEPT.containsKey(screen) || REMOVING.contains(screen)
                || WorldPack.in(context).isEmpty()) {
            return;
        }
        List<Dimension> overridden = overridden(context, true);
        if (overridden.isEmpty()) {
            removePack(screen);
            return;
        }
        StatePack.Folder pack = StatePack.of(DataPacks.packFormats(), List.of(), Set.copyOf(overridden));
        if (!WorldPack.has(context, pack.id()) && !pack.id().equals(FITTING.put(screen, pack.id()))) {
            WorldPack.add(screen, pack, () -> blocked(screen, overridden.get(0)));
        }
    }

    /**
     * Whether the world on the screen stands on Flatgen's copies of its biomes, as a world keeping stated layers does;
     * not once the game's own editor has given it layers without them.
     */
    private static boolean onCopies(WorldCreationContext context) {
        Preset world = FlatSettings.toPreset(context);
        return Arrays.stream(Dimension.values()).map(world::stack).flatMap(Optional::stream)
                .anyMatch(stack -> BiomeCopy.copied(stack.biome()).isPresent());
    }

    /** Applies a kept preset with its blocks as they are by default, Flatgen's pack gone, and deletes the pack. */
    private static void packGone(CreateWorldScreen screen, Applied kept) {
        HolderLookup.Provider registries = WorldCreation.context(screen).worldgenLoadContext();
        PresetAtDone.apply(screen, kept.preset(), registries, kept.installed());
        WorldPack.discard(screen);
    }

    /** Applies the preset as the world keeps it, the world's data packs being as it needs, then what waits for it. */
    private static void keep(CreateWorldScreen screen, Applied applied, HolderLookup.Provider registries) {
        Optional<Dimension> losing = applied.pack().flatMap(pack -> losing(WorldCreation.context(screen), pack));
        if (losing.isPresent()) {
            blocked(screen, losing.get());
            return;
        }
        PresetAtDone.apply(screen, StatedPresets.forTheWorld(applied.preset()), registries, applied.installed());
        if (applied.preset().hasStates()) {
            KEPT.put(screen, applied);
        }
        settle(screen);
    }

    private static boolean isIn(WorldCreationContext context, Applied applied) {
        return applied.pack().map(pack -> WorldPack.has(context, pack)).orElse(WorldPack.in(context).isEmpty());
    }

    /** A dimension Flatgen's pack overrides that another pack, above it, still makes. */
    private static Optional<Dimension> losing(WorldCreationContext context, String pack) {
        return Arrays.stream(Dimension.values()).filter(dimension -> StatePack.overrides(pack, dimension)
                && WorldCreation.packDecides(context, dimension)).findFirst();
    }

    /**
     * An enabled override can still lose to a pack above it. Stop any pending direct creation, and say so once the game
     * has shown the Create World screen, which it does after a reload.
     */
    private static void blocked(CreateWorldScreen screen, Dimension dimension) {
        failed(screen, "Another pack still controls the dimension " + dimension.key());
        String title = switch (dimension) {
            case OVERWORLD -> "flatgen.conflict.title";
            case NETHER -> "flatgen.dimension.nether";
            case END -> "flatgen.dimension.end";
        };
        ClientTasks.later(() -> Screens.show(new AlertScreen(() -> Screens.show(screen), Component.translatable(title),
                Component.translatable("flatgen.conflict.blocked"))));
    }

    /** The game kept the world's data packs as they were: the Create World screen shows, the preset as applied. */
    private static void failed(CreateWorldScreen screen, String message) {
        WAITING.remove(screen);
        SETTLED.remove(screen);
        Flatgen.LOGGER.warn(message);
        if (Screens.current() != screen) {
            Screens.show(screen);
        }
    }
}
