package dev.flatgen.exports.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Preset;
import dev.flatgen.preset.rules.TestPresets;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A stated preset's world preset pointed at the biome copies its datapack carries. */
class StatedExportsTest {
    private static final String PRESET = "{\"dimensions\":{"
            + "\"minecraft:overworld\":{\"generator\":{\"type\":\"minecraft:flat\",\"settings\":"
            + "{\"biome\":\"minecraft:plains\",\"features\":false,\"layers\":[]}}},"
            + "\"minecraft:the_nether\":{\"generator\":{\"type\":\"minecraft:noise\",\"settings\":\"nether\"}}}}";

    @Test
    void pointsTheCopiedDimensionsAtTheirCopiesWithFeaturesOn() {
        JsonObject preset = JsonParser.parseString(StatedExports.onCopies(PRESET,
                Map.of("minecraft:overworld", "flatgen:overworld/minecraft/plains"))).getAsJsonObject();
        JsonObject settings = preset.getAsJsonObject("dimensions").getAsJsonObject("minecraft:overworld")
                .getAsJsonObject("generator").getAsJsonObject("settings");
        assertEquals("flatgen:overworld/minecraft/plains", settings.get("biome").getAsString());
        assertEquals(true, settings.get("features").getAsBoolean());
        assertEquals("nether", preset.getAsJsonObject("dimensions").getAsJsonObject("minecraft:the_nether")
                .getAsJsonObject("generator").get("settings").getAsString());
    }

    @Test
    void namesEachDimensionsCopyWhereTheWorldStandsOnOne() {
        Preset world = TestPresets.TALL_FLAT.withBiome("flatgen:overworld/minecraft/plains");
        assertEquals(Map.of(Dimension.OVERWORLD, "flatgen:overworld/minecraft/plains"), StatedExports.copies(world));
        assertEquals(Map.of(), StatedExports.copies(TestPresets.TALL_FLAT));
    }
}
