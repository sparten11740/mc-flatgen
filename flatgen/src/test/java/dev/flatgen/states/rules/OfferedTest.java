package dev.flatgen.states.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The rows the dialog offers for a block, their words, and the chip's words for a state. */
class OfferedTest {
    @Test
    void offersTheNamedPropertiesInItsOrderAndTheRestOnlyInAdvanced() {
        assertEquals(List.of("facing", "half", "waterlogged"), names(Offered.rows(TestBlocks.STAIRS, false)));
        List<Offered.Row> advanced = Offered.rows(TestBlocks.STAIRS, true);
        assertEquals(List.of("facing", "half", "waterlogged", "shape"), names(advanced));
        assertFalse(advanced.get(3).offered());
        assertEquals(List.of("straight", "inner_left", "inner_right", "outer_left", "outer_right"),
                advanced.get(3).values());
    }

    @Test
    void offersATwoBlockPlantsHalfAsTopAndBottom() {
        assertTrue(Offered.isTwoBlock(TestBlocks.TALL_GRASS));
        assertFalse(Offered.isTwoBlock(TestBlocks.STAIRS));
        List<Offered.Row> rows = Offered.rows(TestBlocks.TALL_GRASS, false);
        assertEquals(List.of(new Offered.Row("half", List.of("upper", "lower"), true)), rows);
        assertEquals(translated("flatgen.state.half.top"), Offered.value(rows.get(0), "upper"));
        assertEquals(translated("flatgen.state.half.bottom"), Offered.value(rows.get(0), "lower"));
        assertEquals(Map.of("half", "upper"), Offered.half(TestBlocks.TALL_GRASS, Offered.UPPER));
        assertEquals(Map.of(), Offered.half(TestBlocks.TALL_GRASS, Offered.LOWER));
        assertEquals(Map.of(), Offered.half(TestBlocks.STAIRS, Offered.UPPER));
    }

    @Test
    void namesARowAndItsValuesInTheEditorsWordsAndAnAdvancedOneInTheGames() {
        List<Offered.Row> rows = Offered.rows(TestBlocks.STAIRS, true);
        assertEquals(translated("flatgen.state.facing"), Offered.label(rows.get(0)));
        assertEquals(translated("flatgen.state.facing.east"), Offered.value(rows.get(0), "east"));
        assertEquals(translated("flatgen.state.water.in"), Offered.value(rows.get(2), "true"));
        assertEquals(new Offered.Words(Optional.empty(), "Shape"), Offered.label(rows.get(3)));
        assertEquals(new Offered.Words(Optional.empty(), "inner_left"), Offered.value(rows.get(3), "inner_left"));
    }

    @Test
    void callsASlabsKindItsHalfAndAChestsItsKind() {
        assertEquals(translated("flatgen.state.half"), Offered.label(Offered.rows(TestBlocks.SLAB, false).get(0)));
        Offered.Row chestType = Offered.rows(TestBlocks.CHEST, false).get(1);
        assertEquals(translated("flatgen.state.type"), Offered.label(chestType));
        assertEquals(new Offered.Words(Optional.empty(), "left"), Offered.value(chestType, "left"));
    }

    @Test
    void countsACropsGrowthFromOneAndASnowLayersDepthInEighths() {
        Offered.Row age = new Offered.Row("age", List.of("0", "1", "2", "3", "4", "5", "6", "7"), true);
        assertEquals(new Offered.Words(Optional.of("flatgen.state.age.value"), "8"), Offered.value(age, "7"));
        Offered.Row layers = new Offered.Row("layers", List.of("1", "2", "3", "4", "5", "6", "7", "8"), true);
        assertEquals(new Offered.Words(Optional.of("flatgen.state.layers.value"), "4"), Offered.value(layers, "4"));
    }

    @Test
    void saysTheFirstPropertyAndThenWhatDiffersFromTheBlockOnTheChip() {
        assertEquals(List.of(translated("flatgen.state.facing.north")),
                words(Offered.chip(TestBlocks.STAIRS, Map.of(), false)));
        assertEquals(List.of(translated("flatgen.state.facing.east"), translated("flatgen.state.water.in")),
                words(Offered.chip(TestBlocks.STAIRS, Map.of("facing", "east", "waterlogged", "true"), false)));
        assertEquals(List.of("facing=east", "waterlogged=true"), Offered.chip(TestBlocks.STAIRS,
                Map.of("facing", "east", "waterlogged", "true"), false).stream()
                .map(shown -> shown.row().name() + "=" + shown.value()).toList());
        assertEquals(List.of(translated("flatgen.state.facing.north"), translated("flatgen.state.half.top")),
                words(Offered.chip(TestBlocks.STAIRS, Map.of("half", "top"), false)));
        assertEquals(List.of(), Offered.chip(BlockProperties.NONE, Map.of(), true));
    }

    @Test
    void saysAdvancedsPropertiesOnTheChipInAdvancedOnly() {
        assertEquals(List.of("facing=north", "shape=inner_left"), Offered.chip(TestBlocks.STAIRS,
                Map.of("shape", "inner_left"), true).stream().map(shown -> shown.row().name() + "=" + shown.value())
                .toList());
        assertEquals(List.of("facing=north"), Offered.chip(TestBlocks.STAIRS, Map.of("shape", "inner_left"), false)
                .stream().map(shown -> shown.row().name() + "=" + shown.value()).toList());
    }

    private static Offered.Words translated(String key) {
        return new Offered.Words(Optional.of(key), "");
    }

    private static List<Offered.Words> words(List<Offered.Shown> shown) {
        return shown.stream().map(Offered.Shown::words).toList();
    }

    private static List<String> names(List<Offered.Row> rows) {
        return rows.stream().map(Offered.Row::name).toList();
    }
}
