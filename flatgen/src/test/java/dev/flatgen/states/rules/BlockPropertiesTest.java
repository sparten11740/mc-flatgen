package dev.flatgen.states.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** A block's properties: the values it takes, and a state as a layer keeps it. */
class BlockPropertiesTest {
    @Test
    void takesOnlyTheValuesItDefines() {
        assertTrue(TestBlocks.STAIRS.allows("facing", "east"));
        assertFalse(TestBlocks.STAIRS.allows("facing", "up"));
        assertFalse(TestBlocks.STAIRS.allows("axis", "x"));
    }

    @Test
    void keepsOnlyWhatDiffersFromTheBlockAsItComes() {
        assertEquals(Map.of("facing", "east"), TestBlocks.STAIRS.kept(Map.of("facing", "east", "half", "bottom",
                "axis", "x", "shape", "round")));
        assertEquals(Map.of(), TestBlocks.STAIRS.kept(Map.of("facing", "north")));
    }

    @Test
    void setsOnePropertyAndKeepsTheStateAsALayerDoes() {
        assertEquals(Map.of("facing", "east", "half", "top"),
                TestBlocks.STAIRS.with(Map.of("facing", "east"), "half", "top"));
        assertEquals(Map.of(), TestBlocks.STAIRS.with(Map.of("facing", "east"), "facing", "north"));
    }

    @Test
    void fillsAWholeStateWithTheBlocksValuesWhereTheStateGivesNone() {
        assertEquals(Map.of("facing", "east", "half", "bottom", "shape", "straight", "waterlogged", "true"),
                TestBlocks.STAIRS.whole(Map.of("facing", "east", "waterlogged", "true")));
    }
}
