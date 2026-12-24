package dev.flatgen.gametest;

import static dev.flatgen.gametest.FlatgenTests.check;

import com.google.gson.JsonParser;
import dev.flatgen.mc.DataPacks;
import dev.flatgen.mc.Exports;
import dev.flatgen.mc.FlatSettings;
import dev.flatgen.mc.WorldTypes;
import dev.flatgen.options.PresetAtDone;
import dev.flatgen.packs.PackFolders;
import dev.flatgen.packs.rules.PackFiles;
import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Layer;
import dev.flatgen.preset.rules.MissingIds;
import dev.flatgen.preset.rules.Preset;
import dev.flatgen.preset.rules.Stack;
import dev.flatgen.states.rules.StatePack;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
//? if >=1.21 {
import net.minecraft.server.packs.PackLocationInfo;
//?}

/** The Nether's and the End's own stacks (F22): their settings generate their layers, and a world preset keeps them. */
final class DimensionGameTests {
    private static final Stack NETHER = new Stack(List.of(new Layer("minecraft:bedrock", 1),
            new Layer("minecraft:netherrack", 3), new Layer("minecraft:soul_sand", 1)), "minecraft:soul_sand_valley");
    private static final Stack END = new Stack(List.of(new Layer("minecraft:end_stone", 2)), "minecraft:the_end");
    private static final Preset BOTH = new Preset("Three flats", "minecraft:grass_block",
            List.of(new Layer("minecraft:bedrock", 1), new Layer("minecraft:grass_block", 1)), "minecraft:plains",
            Optional.of(List.of()), false, false, Map.of())
            .withStack(Dimension.NETHER, Optional.of(NETHER)).withStack(Dimension.END, Optional.of(END));

    private DimensionGameTests() {
    }

    static Map<String, Consumer<GameTestHelper>> tests() {
        Map<String, Consumer<GameTestHelper>> tests = new LinkedHashMap<>();
        tests.put("a Nether stack generates its layers and biome", DimensionGameTests::netherGenerates);
        tests.put("a world preset gives the Nether and the End their stacks and keeps their types",
                DimensionGameTests::worldPresetKeepsStacks);
        tests.put("a world preset without stacks leaves the Nether and the End as the game makes them",
                DimensionGameTests::worldPresetWithoutStacks);
        tests.put("giving a flat Nether back puts its world type's generator back",
                DimensionGameTests::givingBackAfterDone);
        tests.put("parts the Nether and the End lack in this game are found", DimensionGameTests::missingIdsInStacks);
        tests.put("the last pack with a data file is the one found to hold it", DimensionGameTests::holderIsLast);
        tests.put("Flatgen's world pack hides another pack's Nether from the game and leaves its End",
                DimensionGameTests::packHidesTheNether);
        return tests;
    }

    private static void netherGenerates(GameTestHelper helper) {
        FlatLevelGeneratorSettings settings = FlatSettings.toSettings(NETHER, helper.getLevel().registryAccess());
        PresetGameTests.checkGenerates(settings, NETHER.layers(), "the Nether's stack");
        String biome = settings.getBiome().unwrapKey().map(key -> key.location().toString()).orElse("");
        check(biome.equals(NETHER.biome()), "the Nether's biome is " + biome);
    }

    private static void worldPresetKeepsStacks(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        Map<ResourceKey<LevelStem>, LevelStem> dimensions = dimensions(BOTH, registries);
        checkFlat(dimensions.get(LevelStem.NETHER), NETHER, registries, "the Nether");
        checkFlat(dimensions.get(LevelStem.END), END, registries, "the End");
        check(dimensions.get(LevelStem.NETHER).type().is(BuiltinDimensionTypes.NETHER), "the Nether's type changed");
        check(dimensions.get(LevelStem.END).type().is(BuiltinDimensionTypes.END), "the End's type changed");
    }

    private static void worldPresetWithoutStacks(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        Map<ResourceKey<LevelStem>, LevelStem> dimensions = dimensions(
                BOTH.withStack(Dimension.NETHER, Optional.empty()).withStack(Dimension.END, Optional.empty()),
                registries);
        check(!(dimensions.get(LevelStem.NETHER).generator() instanceof FlatLevelSource), "the Nether is superflat");
        check(!(dimensions.get(LevelStem.END).generator() instanceof FlatLevelSource), "the End is superflat");
    }

    private static void givingBackAfterDone(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        Map<ResourceKey<LevelStem>, LevelStem> normal = WorldTypes.defaultDimensions(registries).orElseThrow();
        Map<ResourceKey<LevelStem>, LevelStem> flat = WorldTypes.withOtherDimensions(normal, normal,
                FlatSettings.otherDimensions(BOTH, registries));
        check(flat.get(LevelStem.NETHER).generator() instanceof FlatLevelSource, "Done left the Nether as it was");
        Map<ResourceKey<LevelStem>, LevelStem> givenBack = WorldTypes.withOtherDimensions(flat, normal,
                Map.of(Dimension.NETHER, Optional.empty()));
        check(givenBack.get(LevelStem.NETHER) == normal.get(LevelStem.NETHER),
                "the Nether given back is not its world type's");
        check(givenBack.get(LevelStem.END).generator() instanceof FlatLevelSource, "the End lost its stack");
    }

    private static void missingIdsInStacks(GameTestHelper helper) {
        Preset modded = BOTH.withStack(Dimension.NETHER, Optional.of(new Stack(List.of(new Layer("nomod:ash", 2)),
                "nomod:ash_wastes")));
        MissingIds missing = FlatSettings.missingIds(modded, helper.getLevel().registryAccess());
        check(missing.blocks().equals(List.of("nomod:ash")), "missing blocks were " + missing.blocks());
        check(missing.biomes().equals(List.of("nomod:ash_wastes")), "missing biomes were " + missing.biomes());
    }

    private static void packHidesTheNether(GameTestHelper helper) {
        Map<String, String> other = Map.of(
                "pack.mcmeta", PackFiles.dataMcmeta(DataPacks.packFormats(), "Other", List.of()),
                "data/minecraft/dimension/the_nether.json", "{}", "data/minecraft/dimension/the_end.json", "{}");
        StatePack.Folder flatgen = StatePack.of(DataPacks.packFormats(), List.of(), Set.of(Dimension.NETHER));
        try {
            Path folder = Files.createTempDirectory("flatgen-packs");
            try (PackResources below = pack(folder, "other", other);
                    PackResources above = pack(folder, flatgen.name(), flatgen.files());
                    MultiPackResourceManager game = new MultiPackResourceManager(PackType.SERVER_DATA,
                            List.of(below, above))) {
                var found = FileToIdConverter.json("dimension").listMatchingResources(game).keySet();
                check(found.equals(Set.of(ResourceLocation.tryParse("minecraft:dimension/the_end.json"))),
                        "of the other pack's Nether and End the game finds " + found);
            } finally {
                PackFolders.delete(folder, name -> true);
                Files.deleteIfExists(folder);
            }
        } catch (IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    /** A data pack of this name and these files, by path, written into this folder of packs. */
    private static PackResources pack(Path packs, String name, Map<String, String> files) throws IOException {
        PackFolders.replace(packs, name::equals, name, files);
        Path folder = packs.resolve(name);
        //? if >=1.21 {
        return new PathPackResources(new PackLocationInfo(name, Component.literal(name), PackSource.WORLD,
                Optional.empty()), folder);
        //?} else {
        /*return new PathPackResources(name, folder, false);
        *///?}
    }

    /** The game's own pack and the fixture's both have the tag of the World tab's world types. */
    private static void holderIsLast(GameTestHelper helper) {
        PackRepository packs = helper.getLevel().getServer().getPackRepository();
        String fixture = holder(packs, "flatgen_fixture:worldgen/world_preset/end_sea.json").orElse("none");
        String both = holder(packs, "minecraft:tags/worldgen/world_preset/normal.json").orElse("none");
        check(!fixture.equals("none") && !fixture.equals("vanilla"), "the fixture's file is held by " + fixture);
        check(both.equals(fixture), "the file both have is held by " + both + ", not " + fixture);
        check(holder(packs, "flatgen_fixture:none.json").isEmpty(), "a file no pack has is held by one");
    }

    private static Optional<String> holder(PackRepository packs, String file) {
        return DataPacks.holderOf(packs, ResourceLocation.tryParse(file)).map(DataPacks.Holder::pack);
    }

    private static Map<ResourceKey<LevelStem>, LevelStem> dimensions(Preset preset,
            RegistryAccess registries) {
        String json = Exports.worldPreset(PresetAtDone.settings(preset, registries, List.of()),
                FlatSettings.otherDimensions(preset, registries), registries);
        WorldPreset decoded = FlatSettings.orThrow(
                WorldPreset.DIRECT_CODEC.parse(FlatSettings.ops(registries), JsonParser.parseString(json)));
        return WorldTypes.byKey(decoded.createWorldDimensions());
    }

    private static void checkFlat(LevelStem stem, Stack stack, RegistryAccess registries, String name) {
        if (!(stem.generator() instanceof FlatLevelSource flat)) {
            throw FlatgenTests.failure(name + " is not superflat");
        }
        List<String> layers = flat.settings().getLayersInfo().stream().map(FlatLayerInfo::toString).toList();
        List<String> wanted = FlatSettings.toSettings(stack, registries).getLayersInfo().stream()
                .map(FlatLayerInfo::toString).toList();
        check(layers.equals(wanted), name + "'s layers are " + layers + ", not " + wanted);
    }
}
