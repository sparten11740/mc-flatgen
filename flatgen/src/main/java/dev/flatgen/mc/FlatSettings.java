package dev.flatgen.mc;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Layer;
import dev.flatgen.preset.rules.MissingIds;
import dev.flatgen.preset.rules.Preset;
import dev.flatgen.preset.rules.PresetReading;
import dev.flatgen.preset.rules.Stack;
import dev.flatgen.preset.rules.VanillaSettings;
import dev.flatgen.states.rules.BiomeCopy;
import dev.flatgen.states.rules.BlockProperties;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

/**
 * Presets as the game's superflat settings and back, through the settings' own codec and the JSON of
 * {@link VanillaSettings}, so ids resolve against the registries of the world they are for, modded ones included.
 */
public final class FlatSettings {
    private FlatSettings() {
    }

    /** The preset of these settings, under this name and icon. */
    public static PresetReading toPreset(FlatLevelGeneratorSettings settings, HolderLookup.Provider registries,
            String name, String icon) {
        JsonElement json = orThrow(FlatLevelGeneratorSettings.CODEC.encodeStart(ops(registries), settings));
        return VanillaSettings.fromJson(json.getAsJsonObject(), name, icon);
    }

    /**
     * The preset of a world's dimensions, under this name and icon: these overworld settings, and the Nether's and the
     * End's stacks where those dimensions are superflat.
     */
    public static PresetReading toPreset(FlatLevelGeneratorSettings overworld,
            Map<ResourceKey<LevelStem>, LevelStem> dimensions, HolderLookup.Provider registries, String name,
            String icon) {
        PresetReading read = toPreset(overworld, registries, name, icon);
        Preset preset = read.preset().withOtherStacks(dimension -> WorldTypes.flatSettings(dimensions, dimension)
                .map(settings -> toStack(settings, registries)));
        return new PresetReading(preset, read.problems());
    }

    /** The preset of the world on the Create World screen, its overworld as the screen's superflat settings have it. */
    public static Preset toPreset(WorldCreationContext context) {
        return toPreset(WorldCreation.flatSettings(context), WorldTypes.byKey(context.selectedDimensions()),
                context.worldgenLoadContext(), "", "").preset();
    }

    /**
     * The settings of a preset whose ids all resolve ({@link #missingIds} is empty).
     *
     * @throws IllegalStateException when the game refuses the settings, as it does an unknown block
     */
    public static FlatLevelGeneratorSettings toSettings(Preset preset, HolderLookup.Provider registries) {
        return orThrow(FlatLevelGeneratorSettings.CODEC.parse(ops(registries), VanillaSettings.toJson(preset)));
    }

    /**
     * The ids of a preset the registries lack, and the properties its known blocks lack. The game would refuse an
     * unknown block, but quietly put plains in place of an unknown biome and every structure set in place of an
     * unknown one, so these are found first.
     */
    public static MissingIds missingIds(Preset preset, HolderLookup.Provider registries) {
        List<Stack> stacks = Arrays.stream(Dimension.values()).flatMap(dimension -> preset.stack(dimension).stream())
                .toList();
        List<Layer> layers = stacks.stream().flatMap(stack -> stack.layers().stream()).toList();
        List<String> blocks = missing(layers.stream().map(Layer::block), id -> has(registries, Registries.BLOCK, id));
        return new MissingIds(blocks,
                layers.stream().filter(layer -> !blocks.contains(layer.block())).flatMap(FlatSettings::lacking)
                        .distinct().toList(),
                missing(stacks.stream().map(Stack::biome), id -> has(registries, Registries.BIOME, id)),
                missing(preset.structureSets().orElse(List.of()).stream(),
                        id -> hasSetOrTag(registries, Registries.STRUCTURE_SET, id)));
    }

    /**
     * The superflat settings of a Nether or End stack (F22): its layers and biome, with the structures the biome
     * allows, as the game's default is, so a flat Nether keeps its fortresses, and no decorations or lakes; on a copy
     * of its biome (F34), features on, which the copy keeps to the fills of its stated rows.
     *
     * @throws IllegalStateException when the game refuses the settings, as it does an unknown block
     */
    public static FlatLevelGeneratorSettings toSettings(Stack stack, HolderLookup.Provider registries) {
        boolean onACopy = BiomeCopy.copied(stack.biome()).isPresent();
        return toSettings(new Preset("", "", stack.layers(), stack.biome(), Optional.empty(), onACopy, false,
                Map.of()), registries);
    }

    /** The Nether's and the End's superflat settings a preset gives, each none when it leaves that dimension alone. */
    public static Map<Dimension, Optional<FlatLevelGeneratorSettings>> otherDimensions(Preset preset,
            HolderLookup.Provider registries) {
        Map<Dimension, Optional<FlatLevelGeneratorSettings>> settings = new EnumMap<>(Dimension.class);
        for (Dimension dimension : Dimension.OTHERS) {
            settings.put(dimension, preset.stack(dimension).map(stack -> toSettings(stack, registries)));
        }
        return settings;
    }

    /** A dimension's superflat settings as a stack: their layers and biome. */
    public static Stack toStack(FlatLevelGeneratorSettings settings, HolderLookup.Provider registries) {
        Preset read = toPreset(settings, registries, "", "").preset();
        return new Stack(read.layers(), read.biome());
    }

    /**
     * A codec's result, or its error as an exception.
     *
     * @throws IllegalStateException with the game's message when the codec refused
     */
    public static <T> T orThrow(DataResult<T> result) {
        //? if >=1.21 {
        return result.getOrThrow();
        //?} else
        //return result.getOrThrow(false, message -> { throw new IllegalStateException(message); });
    }

    /** The game's ops for JSON that names registry entries of these registries. */
    public static RegistryOps<JsonElement> ops(HolderLookup.Provider registries) {
        return RegistryOps.create(JsonOps.INSTANCE, registries);
    }

    /** The layer's properties or values its block lacks, as {@link MissingIds#property} writes them. */
    private static Stream<String> lacking(Layer layer) {
        BlockProperties properties = BlockStates.properties(layer.block());
        return layer.state().entrySet().stream()
                .filter(property -> !properties.allows(property.getKey(), property.getValue()))
                .map(property -> MissingIds.property(layer.block(), property.getKey(), property.getValue()));
    }

    private static List<String> missing(Stream<String> ids, Predicate<String> isKnown) {
        return ids.distinct().filter(isKnown.negate()).collect(Collectors.toList());
    }

    private static <T> boolean has(HolderLookup.Provider registries, ResourceKey<? extends Registry<T>> registry,
            String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location != null
                && registries.lookupOrThrow(registry).get(ResourceKey.create(registry, location)).isPresent();
    }

    private static <T> boolean hasSetOrTag(HolderLookup.Provider registries,
            ResourceKey<? extends Registry<T>> registry, String id) {
        if (!id.startsWith(VanillaSettings.TAG_MARK)) {
            return has(registries, registry, id);
        }
        ResourceLocation location = ResourceLocation.tryParse(id.substring(VanillaSettings.TAG_MARK.length()));
        return location != null
                && registries.lookupOrThrow(registry).get(TagKey.create(registry, location)).isPresent();
    }
}
