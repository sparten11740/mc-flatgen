package dev.flatgen.preset.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A layer's block state: the properties the player set, ordered by name, its own, and kept as the layer changes. */
class LayerTest {
    private static final Map<String, String> UPSIDE_DOWN_EAST = Map.of("half", "top", "facing", "east");

    @Test
    void hasNoStateWhenGivenNone() {
        Layer stone = new Layer("minecraft:stone", 1);
        assertEquals(Map.of(), stone.state());
        assertFalse(stone.hasState());
    }

    @Test
    void keepsItsStateOrderedByPropertyAndAsItsOwn() {
        Map<String, String> given = new HashMap<>(UPSIDE_DOWN_EAST);
        Layer stairs = new Layer("minecraft:oak_stairs", 1, given);
        given.put("waterlogged", "true");
        assertEquals(List.of("facing", "half"), List.copyOf(stairs.state().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> stairs.state().put("waterlogged", "true"));
        assertTrue(stairs.hasState());
    }

    @Test
    void keepsItsStateAtAnotherHeight() {
        assertEquals(new Layer("minecraft:oak_stairs", 3, UPSIDE_DOWN_EAST),
                new Layer("minecraft:oak_stairs", 1, UPSIDE_DOWN_EAST).withHeight(3));
    }
}
