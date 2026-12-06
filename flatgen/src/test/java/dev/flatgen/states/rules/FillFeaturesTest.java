package dev.flatgen.states.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** A stated row read back from the game's fill_layer feature, however the game's version writes it. */
class FillFeaturesTest {
    private static final StateRows.Fill TOP_SLAB = new StateRows.Fill(31, "minecraft:oak_slab",
            Map.of("type", "top", "waterlogged", "true"));

    @Test
    void readsAFillWrittenWithItsConfigAsBefore26Point3() {
        assertEquals(Optional.of(TOP_SLAB), FillFeatures.read(JsonParser.parseString("""
                {"feature": {"type": "minecraft:fill_layer", "config": {"height": 31, "state": {
                  "Name": "minecraft:oak_slab", "Properties": {"type": "top", "waterlogged": "true"}}}},
                 "placement": []}""")));
    }

    @Test
    void readsAFillWrittenBesideItsTypeAsFrom26Point3() {
        assertEquals(Optional.of(TOP_SLAB), FillFeatures.read(JsonParser.parseString("""
                {"feature": {"type": "minecraft:fill_layer", "height": 31, "state": {
                  "id": "minecraft:oak_slab", "properties": {"type": "top", "waterlogged": "true"}}},
                 "placement": []}""")));
    }

    @Test
    void dropsThePropertiesThatHaveTheirDefaultValue() {
        StateRows.Fill whole = new StateRows.Fill(31, "minecraft:oak_slab", Map.of("type", "top", "waterlogged",
                "false"));
        assertEquals(new StateRows.Fill(31, "minecraft:oak_slab", Map.of("type", "top")),
                whole.withoutDefaults(Map.of("type", "bottom", "waterlogged", "false")));
    }

    @Test
    void readsNoFillFromAnotherFeature() {
        assertEquals(Optional.empty(), FillFeatures.read(JsonParser.parseString(
                "{\"feature\": \"minecraft:lake_lava_underground\", \"placement\": []}")));
        assertEquals(Optional.empty(), FillFeatures.read(JsonParser.parseString(
                "{\"feature\": {\"type\": \"minecraft:ore\", \"config\": {}}, \"placement\": []}")));
        assertEquals(Optional.empty(), FillFeatures.read(JsonParser.parseString("\"minecraft:early\"")));
    }
}
