package dev.flatgen.preset.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The game's superflat code, written as its presets screen writes it and read as it reads it. */
class VanillaCodeTest {
    private static final String TALL_FLAT =
            "minecraft:bedrock,100*minecraft:stone,2*minecraft:dirt,minecraft:grass_block;minecraft:plains";

    @Test
    void writesLayersBottomUpWithHeightsAboveOneThenTheBiome() {
        assertEquals(TALL_FLAT, VanillaCode.write(TestPresets.TALL_FLAT));
    }

    @Test
    void writesAnEmptyWorldAsItsBiomeAlone() {
        Preset empty = new Preset("", "", List.of(), "minecraft:the_void", Optional.empty(), false, false, Map.of());
        assertEquals(";minecraft:the_void", VanillaCode.write(empty));
    }

    @Test
    void readsWhatItWrites() {
        VanillaCode.Reading reading = VanillaCode.read(TALL_FLAT);
        assertEquals(TestPresets.TALL_FLAT.layers(), reading.layers());
        assertEquals("minecraft:plains", reading.biome());
        assertEquals(List.of(), reading.problems());
    }

    @Test
    void takesPlainsWhenTheBiomeIsLeftOutAndIgnoresSpaces() {
        VanillaCode.Reading reading = VanillaCode.read(" minecraft:bedrock , 3 * minecraft:dirt ");
        assertEquals(List.of(new Layer("minecraft:bedrock", 1), new Layer("minecraft:dirt", 3)), reading.layers());
        assertEquals(Preset.DEFAULT_BIOME, reading.biome());
        assertEquals(List.of(), reading.problems());
    }

    @Test
    void readsIdsWithoutANamespaceAsTheGamesAndIgnoresATrailingComma() {
        VanillaCode.Reading reading = VanillaCode.read("bedrock,2*stone,;plains");
        assertEquals(List.of(new Layer("minecraft:bedrock", 1), new Layer("minecraft:stone", 2)), reading.layers());
        assertEquals("minecraft:plains", reading.biome());
        assertEquals(List.of(), reading.problems());
    }

    @Test
    void saysWhereTheCodeFirstNamesEachBlockAndTheBiomeTheGameLacks() {
        String code = "minecraft:stone, 2*glow_rock,minecraft:glow_rock_wall,glow_rock; nomod:glowing";
        VanillaCode.Reading reading = VanillaCode.read(code);
        MissingIds missing = new MissingIds(List.of("minecraft:glow_rock"), List.of(), List.of("nomod:glowing"),
                List.of());
        assertEquals(List.of(
                new VanillaCode.Problem(VanillaCode.Kind.UNKNOWN_BLOCK, 19, 28, "glow_rock"),
                new VanillaCode.Problem(VanillaCode.Kind.UNKNOWN_BIOME, 65, 78, "nomod:glowing")),
                VanillaCode.unknownIds(reading, missing));
    }

    @Test
    void writesAStatedLayerAsTheGamesCommandsWriteABlockState() {
        Preset stated = TestPresets.TALL_FLAT.withLayers(List.of(new Layer("minecraft:bedrock", 1),
                new Layer("minecraft:oak_stairs", 2, Map.of("half", "top", "facing", "east"))));
        assertEquals("minecraft:bedrock,2*minecraft:oak_stairs[facing=east,half=top];minecraft:plains",
                VanillaCode.write(stated));
    }

    @Test
    void readsAStatedLayerWithTheCommasInItsBrackets() {
        VanillaCode.Reading reading = VanillaCode.read("bedrock,2*oak_stairs[facing=east,half=top],stone;plains");
        assertEquals(List.of(new Layer("minecraft:bedrock", 1),
                new Layer("minecraft:oak_stairs", 2, Map.of("facing", "east", "half", "top")),
                new Layer("minecraft:stone", 1)), reading.layers());
        assertEquals(new VanillaCode.Part(10, 20, "oak_stairs"), reading.blocks().get(1));
        assertEquals(new VanillaCode.Part(20, 42, "[facing=east,half=top]"), reading.states().get(1));
        assertEquals(new VanillaCode.Part(48, 48, ""), reading.states().get(2));
        assertEquals(List.of(), reading.problems());
    }

    @Test
    void saysAStateItCannotReadIsUnreadable() {
        assertEquals(List.of(new VanillaCode.Problem(VanillaCode.Kind.UNREADABLE_LAYER, 6, 25, "oak_stairs[facing]")),
                VanillaCode.read("stone,oak_stairs[facing] ,dirt").problems().subList(0, 1));
        assertEquals(VanillaCode.Kind.UNREADABLE_LAYER,
                VanillaCode.read("stone,oak_stairs[facing=east").problems().get(0).kind());
    }

    @Test
    void keepsPartingLayersAfterAStrayClosingBracket() {
        VanillaCode.Reading reading = VanillaCode.read("minecraft:stone],minecraft:dirt");
        assertEquals(List.of(new Layer("minecraft:dirt", 1)), reading.layers());
        assertEquals(List.of(new VanillaCode.Problem(VanillaCode.Kind.UNREADABLE_LAYER, 0, 16, "minecraft:stone]")),
                reading.problems());
    }

    @Test
    void saysWhereTheCodeFirstWritesAPropertyItsBlockLacks() {
        String code = "oak_stairs[facing=up],oak_stairs[facing=up]";
        MissingIds missing = new MissingIds(List.of(), List.of(MissingIds.property("minecraft:oak_stairs", "facing",
                "up")), List.of(), List.of());
        assertEquals(List.of(new VanillaCode.Problem(VanillaCode.Kind.UNKNOWN_PROPERTY, 10, 21, "[facing=up]")),
                VanillaCode.unknownIds(VanillaCode.read(code), missing));
    }

    @Test
    void saysAnEmptyLayerBeforeOthersIsUnreadable() {
        assertEquals(List.of(new VanillaCode.Problem(VanillaCode.Kind.UNREADABLE_LAYER, 0, 0, "")),
                VanillaCode.read(",minecraft:stone").problems());
    }

    @Test
    void saysWhichLayerItCannotReadAndWhere() {
        VanillaCode.Reading reading = VanillaCode.read("minecraft:bedrock,x*minecraft:stone,0*minecraft:dirt,Stone");
        assertEquals(List.of(new Layer("minecraft:bedrock", 1)), reading.layers());
        assertEquals(List.of(
                new VanillaCode.Problem(VanillaCode.Kind.UNREADABLE_LAYER, 18, 35, "x*minecraft:stone"),
                new VanillaCode.Problem(VanillaCode.Kind.UNREADABLE_LAYER, 36, 52, "0*minecraft:dirt"),
                new VanillaCode.Problem(VanillaCode.Kind.UNREADABLE_LAYER, 53, 58, "Stone")), reading.problems());
    }

    @Test
    void saysWhenThereAreNoLayers() {
        assertEquals(List.of(new VanillaCode.Problem(VanillaCode.Kind.NO_LAYERS, 0, 0, "")),
                VanillaCode.read(";minecraft:plains").problems());
        assertEquals(VanillaCode.Kind.NO_LAYERS, VanillaCode.read("").problems().get(0).kind());
        assertEquals(VanillaCode.Kind.NO_LAYERS, VanillaCode.read(",,;minecraft:plains").problems().get(0).kind());
    }
}
