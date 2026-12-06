package dev.flatgen.states.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Layer;
import dev.flatgen.preset.rules.Preset;
import dev.flatgen.preset.rules.Stack;
import dev.flatgen.preset.rules.TestPresets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** A preset with stated layers as the world's settings keep it, and back from what its copies read back as. */
class StatedPresetsTest {
    private static final Map<String, String> EAST = Map.of("facing", "east");
    /** Stairs over bedrock, a plain Nether and an End of snow eight layers deep. */
    private static final Preset STAIRS = TestPresets.TALL_FLAT.withLayers(List.of(new Layer("minecraft:bedrock", 1),
            new Layer("minecraft:oak_stairs", 2, EAST))).withDecorations(false, false)
            .withStack(Dimension.NETHER, Optional.of(new Stack(List.of(new Layer("minecraft:bedrock", 1),
                    new Layer("minecraft:netherrack", 3)), "minecraft:nether_wastes")))
            .withStack(Dimension.END, Optional.of(new Stack(List.of(new Layer("minecraft:snow", 1,
                    Map.of("layers", "8"))), "minecraft:the_end")));

    @Test
    void keepsEachStatedDimensionsRowsAsStandInsOnItsCopyAndTheOverworldsFeaturesOn() {
        Preset world = StatedPresets.forTheWorld(STAIRS);
        assertEquals(StateRows.standIns(STAIRS.layers()), world.layers());
        assertEquals("flatgen:overworld/minecraft/plains", world.biome());
        assertEquals(true, world.decorations());
        assertEquals(STAIRS.stack(Dimension.NETHER), world.stack(Dimension.NETHER));
        assertEquals(Optional.of(new Stack(List.of(new Layer(StateRows.STAND_IN, 1)), "flatgen:end/minecraft/the_end")),
                world.stack(Dimension.END));
    }

    @Test
    void leavesAPresetWithoutStatedLayersAsItIs() {
        assertEquals(TestPresets.TALL_FLAT, StatedPresets.forTheWorld(TestPresets.TALL_FLAT));
    }

    @Test
    void restoresThePresetFromWhatTheCopiesReadBackAs() {
        Preset world = StatedPresets.forTheWorld(STAIRS);
        Map<Dimension, BiomeCopy.ReadBack> readBacks = Map.of(
                Dimension.OVERWORLD, new BiomeCopy.ReadBack(StateRows.fills(STAIRS.layers()), false),
                Dimension.END, new BiomeCopy.ReadBack(StateRows.fills(STAIRS.stack(Dimension.END).orElseThrow()
                        .layers()), false));
        assertEquals(STAIRS, StatedPresets.restored(world, readBacks));
    }

    @Test
    void givesACopyTheBiomeItCopiesEvenWhenItReadsBackAsNothing() {
        Preset world = StatedPresets.forTheWorld(STAIRS);
        Preset restored = StatedPresets.restored(world, Map.of());
        assertEquals("minecraft:plains", restored.biome());
        assertEquals(world.layers(), restored.layers());
    }

    @Test
    void keepsOnlyTheValuesABlockHasOtherThanByDefault() {
        Preset given = TestPresets.TALL_FLAT.withLayers(List.of(new Layer("minecraft:oak_stairs", 1,
                Map.of("facing", "north", "half", "top"))));
        assertEquals(List.of(new Layer("minecraft:oak_stairs", 1, Map.of("half", "top"))),
                StatedPresets.kept(given, block -> TestBlocks.STAIRS).layers());
    }
}
