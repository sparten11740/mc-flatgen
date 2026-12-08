package dev.flatgen.states.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.flatgen.preset.rules.Layer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Why a layer won't hold, from what the game makes of its rows, and which of a row's values won't. */
class UnsteadyTest {
    private static final Layer STONE = new Layer("minecraft:stone", 1);
    private static final Map<String, String> STRAIGHT = TestBlocks.STAIRS.whole(Map.of());
    private static final Optional<Unsteady.Reason> BREAKS = Optional.of(new Unsteady.Reason(Unsteady.Kind.BREAKS,
            Optional.empty(), Optional.empty()));

    @Test
    void breaksOnTheLayerBelowWhereItWouldStayOnGrass() {
        Layer snow = new Layer("minecraft:snow", 1);
        assertEquals(Optional.of(new Unsteady.Reason(Unsteady.Kind.BREAKS, Optional.of("minecraft:stone"),
                Optional.empty())), Unsteady.of(List.of(Unsteady.Outcome.breaks(true)), snow, Optional.of(STONE),
                        BlockProperties.NONE));
    }

    @Test
    void breaksOnItsOwnBlockInARowAboveItsLowest() {
        Layer snow = new Layer("minecraft:snow", 2);
        List<Unsteady.Outcome> rows = List.of(Unsteady.Outcome.stays(Map.of()), Unsteady.Outcome.breaks(true));
        assertEquals(Optional.of("minecraft:snow"),
                Unsteady.of(rows, snow, Optional.of(STONE), BlockProperties.NONE).orElseThrow().on());
    }

    @Test
    void breaksWhereItIsWithoutABlockBelowOrForAnotherReason() {
        Layer torch = new Layer("minecraft:wall_torch", 1);
        assertEquals(Optional.empty(), Unsteady.of(List.of(Unsteady.Outcome.breaks(true)), torch, Optional.empty(),
                BlockProperties.NONE).orElseThrow().on());
        assertEquals(Optional.empty(), Unsteady.of(List.of(Unsteady.Outcome.breaks(false)), torch,
                Optional.of(STONE), BlockProperties.NONE).orElseThrow().on());
    }

    @Test
    void countsAChangeInAPropertyThePlayerSet() {
        Layer corner = new Layer("minecraft:oak_stairs", 1, Map.of("shape", "inner_left"));
        Unsteady.Reason reason = Unsteady.of(List.of(Unsteady.Outcome.stays(STRAIGHT)), corner, Optional.of(STONE),
                TestBlocks.STAIRS).orElseThrow();
        assertEquals(Unsteady.Kind.BECOMES, reason.kind());
        assertEquals("shape", reason.becomes().orElseThrow().row().name());
        assertEquals("straight", reason.becomes().orElseThrow().value());
    }

    @Test
    void leavesAChangeTheGameWorksOutItselfUncounted() {
        Map<String, String> joined = new LinkedHashMap<>(STRAIGHT);
        joined.put("shape", "outer_left");
        assertEquals(Optional.empty(), Unsteady.of(List.of(Unsteady.Outcome.stays(joined)),
                new Layer("minecraft:oak_stairs", 1), Optional.of(STONE), TestBlocks.STAIRS));
    }

    @Test
    void holdsWhereEveryRowStaysAsItIs() {
        assertEquals(Optional.empty(), Unsteady.of(List.of(Unsteady.Outcome.stays(STRAIGHT),
                Unsteady.Outcome.stays(STRAIGHT)), new Layer("minecraft:oak_stairs", 2), Optional.of(STONE),
                TestBlocks.STAIRS));
    }

    @Test
    void marksTheValuesThatWontHoldOnlyWhereOthersDo() {
        Map<String, Unsteady.Around> shapes = new LinkedHashMap<>();
        shapes.put("straight", around(Optional.empty(), Optional.empty()));
        shapes.put("inner_left", around(BREAKS, Optional.empty()));
        shapes.put("outer_left", around(BREAKS, Optional.empty()));
        assertEquals(List.of("inner_left", "outer_left"), List.copyOf(Unsteady.marked(shapes).keySet()));
        assertEquals(Map.of(), Unsteady.marked(Map.of("1", around(BREAKS, Optional.empty()),
                "2", around(BREAKS, Optional.empty()))));
    }

    @Test
    void marksAValueTheLayerAboveWontHoldWithWhereItHoldsWithOthers() {
        Map<String, Unsteady.Around> halves = new LinkedHashMap<>();
        halves.put("top", around(Optional.empty(), Optional.empty()));
        halves.put("bottom", around(Optional.empty(), BREAKS));
        assertEquals(Map.of("bottom", new Unsteady.Mark(BREAKS.get(), Unsteady.Side.ABOVE)),
                Unsteady.marked(halves));
    }

    @Test
    void marksTheLayersOwnWhereTheLayerAboveWontHoldWithAnyValue() {
        Map<String, Unsteady.Around> shapes = new LinkedHashMap<>();
        shapes.put("straight", around(Optional.empty(), BREAKS));
        shapes.put("inner_left", around(BREAKS, BREAKS));
        assertEquals(Map.of("inner_left", new Unsteady.Mark(BREAKS.get(), Unsteady.Side.OWN)),
                Unsteady.marked(shapes));
    }

    private static Unsteady.Around around(Optional<Unsteady.Reason> own, Optional<Unsteady.Reason> above) {
        return new Unsteady.Around(own, above, Optional.empty());
    }
}
