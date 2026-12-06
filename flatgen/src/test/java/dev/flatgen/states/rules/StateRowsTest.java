package dev.flatgen.states.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.flatgen.preset.rules.Layer;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Stated layers as cave-air rows in the game's settings and fills in the world's data pack, and back. */
class StateRowsTest {
    private static final Map<String, String> EAST = Map.of("facing", "east");
    private static final List<Layer> STAIRS_ON_BEDROCK = List.of(new Layer("minecraft:bedrock", 1),
            new Layer("minecraft:oak_stairs", 2, EAST), new Layer("minecraft:grass_block", 1));

    @Test
    void makesEachStatedLayerStandInRowsAsDeep() {
        assertEquals(List.of(new Layer("minecraft:bedrock", 1), new Layer(StateRows.STAND_IN, 2),
                new Layer("minecraft:grass_block", 1)), StateRows.standIns(STAIRS_ON_BEDROCK));
    }

    @Test
    void givesAFillForEachStatedRowBottomFirst() {
        assertEquals(List.of(new StateRows.Fill(1, "minecraft:oak_stairs", EAST),
                new StateRows.Fill(2, "minecraft:oak_stairs", EAST)), StateRows.fills(STAIRS_ON_BEDROCK));
    }

    @Test
    void restoresTheLayersTheStandInsStoodFor() {
        assertEquals(STAIRS_ON_BEDROCK,
                StateRows.restored(StateRows.standIns(STAIRS_ON_BEDROCK), StateRows.fills(STAIRS_ON_BEDROCK)));
    }

    @Test
    void leavesARowNothingFillsAsCaveAirAndSplitsRowsFilledDifferently() {
        Map<String, String> snow = Map.of("layers", "8");
        List<StateRows.Fill> fills = List.of(new StateRows.Fill(0, "minecraft:snow", snow),
                new StateRows.Fill(2, "minecraft:oak_stairs", EAST),
                new StateRows.Fill(3, "minecraft:oak_stairs", EAST));
        assertEquals(List.of(new Layer("minecraft:snow", 1, snow), new Layer(StateRows.STAND_IN, 1),
                new Layer("minecraft:oak_stairs", 2, EAST)),
                StateRows.restored(List.of(new Layer(StateRows.STAND_IN, 4)), fills));
    }

    @Test
    void keepsTwoNeighbouringLayersOfTheSameStateApart() {
        List<Layer> twice = List.of(new Layer("minecraft:oak_stairs", 2, EAST),
                new Layer("minecraft:oak_stairs", 3, EAST));
        assertEquals(twice, StateRows.restored(StateRows.standIns(twice), StateRows.fills(twice)));
    }
}
