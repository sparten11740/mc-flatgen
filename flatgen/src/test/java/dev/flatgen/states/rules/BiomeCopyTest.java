package dev.flatgen.states.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.flatgen.preset.rules.Dimension;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** A dimension's copy of its biome: its id, and the copied biome with the fills before its own features. */
class BiomeCopyTest {
    private static final String PLAINS = """
            {"temperature": 0.8, "carvers": ["minecraft:cave"],
             "features": ["minecraft:early", ["minecraft:lake_lava_underground"], [], "#c:ores"]}""";
    /** Plains' own first step, as the game hands it over: each feature inline. */
    private static final JsonArray EARLY = JsonParser.parseString(
            "[{\"feature\": \"minecraft:early\", \"placement\": []}]").getAsJsonArray();
    private static final List<StateRows.Fill> SNOW = List.of(new StateRows.Fill(3, "minecraft:snow",
            Map.of("layers", "8")));
    /** The snow's fill, as the game's codec writes the fill_layer feature from 26.3 on. */
    private static final JsonArray SNOW_FILLS = JsonParser.parseString("""
            [{"feature": {"type": "minecraft:fill_layer", "height": 3,
               "state": {"id": "minecraft:snow", "properties": {"layers": "8"}}}, "placement": []}]""")
            .getAsJsonArray();

    @Test
    void namesACopyByItsDimensionAndTheBiomeItCopies() {
        assertEquals("flatgen:overworld/minecraft/plains", BiomeCopy.id(Dimension.OVERWORLD, "minecraft:plains"));
        assertEquals("flatgen:nether/terralith/ashen_savanna",
                BiomeCopy.id(Dimension.NETHER, "terralith:ashen_savanna"));
        assertEquals(Optional.of("minecraft:plains"), BiomeCopy.copied("flatgen:overworld/minecraft/plains"));
        assertEquals(Optional.empty(), BiomeCopy.copied("minecraft:plains"));
        assertEquals(Optional.empty(), BiomeCopy.copied("flatgen:overworld/plains"));
    }

    @Test
    void fillsFirstThenKeepsTheBiomesOwnFeaturesInlineAndItsOtherStepsAsTheyAreWithDecorations() {
        JsonArray first = SNOW_FILLS.deepCopy();
        first.addAll(EARLY);
        JsonObject copy = BiomeCopy.of(json(PLAINS), EARLY, SNOW_FILLS, true);
        assertEquals(first, copy.getAsJsonArray("features").get(0));
        assertEquals(json(PLAINS).getAsJsonArray("features").get(3), copy.getAsJsonArray("features").get(3));
        assertEquals(json(PLAINS).get("carvers"), copy.get("carvers"));
    }

    @Test
    void keepsOnlyTheFillsWithoutDecorationsAndLeavesTheGivenBiomeAlone() {
        JsonObject plains = json(PLAINS);
        JsonArray steps = BiomeCopy.of(plains, EARLY, SNOW_FILLS, false).getAsJsonArray("features");
        assertEquals(1, steps.size());
        assertEquals(1, steps.get(0).getAsJsonArray().size());
        assertEquals(json(PLAINS), plains);
    }

    @Test
    void readsBackTheFillsAndWhetherTheBiomesOwnFeaturesStayed() {
        assertEquals(new BiomeCopy.ReadBack(SNOW, true), BiomeCopy.readBack(BiomeCopy.of(json(PLAINS), EARLY,
                SNOW_FILLS, true)));
        assertEquals(new BiomeCopy.ReadBack(SNOW, false), BiomeCopy.readBack(BiomeCopy.of(json(PLAINS), EARLY,
                SNOW_FILLS, false)));
    }

    @Test
    void readsBackAStepOfOneFeatureWrittenAsThatFeatureAlone() {
        JsonObject oneRow = json("{\"features\": []}");
        JsonArray steps = new JsonArray();
        steps.add(SNOW_FILLS.get(0));
        oneRow.add("features", steps);
        assertEquals(new BiomeCopy.ReadBack(SNOW, false), BiomeCopy.readBack(oneRow));
        steps.add("minecraft:lake_lava_underground");
        assertEquals(new BiomeCopy.ReadBack(SNOW, true), BiomeCopy.readBack(oneRow));
    }

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }
}
