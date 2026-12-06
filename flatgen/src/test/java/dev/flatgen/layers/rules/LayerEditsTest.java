package dev.flatgen.layers.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import dev.flatgen.editor.rules.EditorState;
import dev.flatgen.editor.rules.World;
import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Layer;
import dev.flatgen.preset.rules.Preset;
import dev.flatgen.preset.rules.TestPresets;
import dev.flatgen.states.rules.TestBlocks;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Each layer edit on the selected layer, kept within the world. */
class LayerEditsTest {
    private static final World OVERWORLD = new World(-64, 384);
    /** The tall flat with its stone selected. */
    private static final EditorState STONE = new EditorState(TestPresets.TALL_FLAT, Dimension.OVERWORLD, 1);

    @Test
    void insertsALayerOfThePickedBlockAtItsPlaceAndSelectsIt() {
        int top = STONE.layers().size();
        EditorState onTop = new LayerEdits.Insert("minecraft:glass", top).apply(STONE, OVERWORLD);
        assertEquals(new Layer("minecraft:glass", 1), onTop.preset().layers().get(top));
        assertEquals(top, onTop.selected());
        EditorState between = new LayerEdits.Insert("minecraft:sand", 2).apply(STONE, OVERWORLD);
        assertEquals(new Layer("minecraft:sand", 1), between.preset().layers().get(2));
        assertEquals(STONE.layers().get(2), between.preset().layers().get(3));
        assertEquals(2, between.selected());
        EditorState atBottom = new LayerEdits.Insert("minecraft:glass", 0).apply(STONE, OVERWORLD);
        assertEquals(new Layer("minecraft:glass", 1), atBottom.preset().layers().get(0));
    }

    @Test
    void insertsWithinTheStackAndNotIntoAFullWorld() {
        int top = STONE.layers().size();
        assertEquals(top, new LayerEdits.Insert("minecraft:glass", top + 3).apply(STONE, OVERWORLD).selected());
        assertEquals(0, new LayerEdits.Insert("minecraft:glass", -1).apply(STONE, OVERWORLD).selected());
        assertSame(STONE, new LayerEdits.Insert("minecraft:glass", 1).apply(STONE, new World(-64, 104)));
    }

    @Test
    void duplicatesTheSelectedLayerBelowItAsDeepAsTheWorldAllowsKeepingItSelected() {
        EditorState copied = new LayerEdits.Duplicate().apply(STONE, OVERWORLD);
        assertEquals(new Layer("minecraft:stone", 100), copied.preset().layers().get(1));
        assertEquals(new Layer("minecraft:stone", 100), copied.preset().layers().get(2));
        assertEquals(2, copied.selected());
        EditorState squeezed = new LayerEdits.Duplicate().apply(STONE, new World(-64, 150));
        assertEquals(new Layer("minecraft:stone", 46), squeezed.preset().layers().get(1));
        assertEquals(new Layer("minecraft:stone", 100), squeezed.preset().layers().get(2));
        assertEquals(2, squeezed.selected());
    }

    @Test
    void removesTheSelectedLayerAndSelectsTheOneBelow() {
        EditorState removed = new LayerEdits.Remove().apply(STONE, OVERWORLD);
        assertEquals(3, removed.preset().layers().size());
        assertEquals(0, removed.selected());
        EditorState bedrockGone = new LayerEdits.Remove().apply(STONE.select(0), OVERWORLD);
        assertEquals(0, bedrockGone.selected());
        assertEquals("minecraft:stone", bedrockGone.preset().layers().get(0).block());
    }

    @Test
    void movesTheSelectedLayerAndKeepsItSelected() {
        EditorState moved = new LayerEdits.Move(3).apply(STONE, OVERWORLD);
        assertEquals("minecraft:stone", moved.preset().layers().get(3).block());
        assertEquals("minecraft:grass_block", moved.preset().layers().get(2).block());
        assertEquals(3, moved.selected());
        assertSame(STONE, new LayerEdits.Move(4).apply(STONE, OVERWORLD));
        assertSame(STONE, new LayerEdits.Move(1).apply(STONE, OVERWORLD));
    }

    @Test
    void setsAHeightOfAtLeastOneAndAtMostWhatTheWorldAllows() {
        assertEquals(50, height(new LayerEdits.SetHeight(50).apply(STONE, OVERWORLD)));
        assertEquals(1, height(new LayerEdits.SetHeight(0).apply(STONE, OVERWORLD)));
        assertEquals(380, height(new LayerEdits.SetHeight(1000).apply(STONE, OVERWORLD)));
        assertEquals(380, LayerEdits.room(STONE, OVERWORLD));
    }

    @Test
    void changesTheHeightByAnAmount() {
        assertEquals(110, height(new LayerEdits.ChangeHeight(10).apply(STONE, OVERWORLD)));
        assertEquals(1, height(new LayerEdits.ChangeHeight(-500).apply(STONE, OVERWORLD)));
    }

    @Test
    void putsTheSurfaceAtAYByTheSelectedLayer() {
        EditorState raised = new LayerEdits.SurfaceAt(64).apply(STONE, OVERWORLD);
        assertEquals(124, height(raised));
        assertEquals(64, OVERWORLD.floor() + raised.preset().height());
        assertEquals(1, height(new LayerEdits.SurfaceAt(-100).apply(STONE, OVERWORLD)));
    }

    @Test
    void replacesTheLayersAndBiomeAndSelectsTheTopLayer() {
        List<Layer> sandy = List.of(new Layer("minecraft:bedrock", 1), new Layer("minecraft:sand", 5));
        EditorState pasted = new LayerEdits.Replace(sandy, "minecraft:desert").apply(STONE, OVERWORLD);
        assertEquals(sandy, pasted.preset().layers());
        assertEquals("minecraft:desert", pasted.preset().biome());
        assertEquals(1, pasted.selected());
        assertSame(STONE, new LayerEdits.Replace(List.of(new Layer("minecraft:stone", 400)), "minecraft:plains")
                .apply(STONE, OVERWORLD));
    }

    @Test
    void leavesAnEmptyStackAsItIs() {
        EditorState empty = new EditorState(TestPresets.TALL_FLAT.withLayers(List.of()), Dimension.OVERWORLD, -1);
        assertSame(empty, new LayerEdits.Remove().apply(empty, OVERWORLD));
        assertSame(empty, new LayerEdits.SetHeight(3).apply(empty, OVERWORLD));
        assertSame(empty, new LayerEdits.Duplicate().apply(empty, OVERWORLD));
    }

    @Test
    void keepsTheSelectedLayersStateThroughCopiesAndHeights() {
        Map<String, String> east = Map.of("facing", "east");
        EditorState stairs = new EditorState(TestPresets.TALL_FLAT.withLayers(List.of(
                new Layer("minecraft:bedrock", 1), new Layer("minecraft:oak_stairs", 2, east))),
                Dimension.OVERWORLD, 1);
        assertEquals(new Layer("minecraft:oak_stairs", 2, east),
                new LayerEdits.Duplicate().apply(stairs, OVERWORLD).preset().layers().get(2));
        assertEquals(new Layer("minecraft:oak_stairs", 5, east),
                new LayerEdits.SetHeight(5).apply(stairs, OVERWORLD).preset().layers().get(1));
        assertEquals(new Layer("minecraft:oak_stairs", 3, east),
                new LayerEdits.ChangeHeight(1).apply(stairs, OVERWORLD).preset().layers().get(1));
    }

    private static int height(EditorState state) {
        Preset preset = state.preset();
        return preset.layers().get(state.selected()).height();
    }

    @Test
    void setsAPropertyOfTheSelectedLayersStateAndDropsItAgainAtTheBlocksValue() {
        EditorState stairs = new EditorState(TestPresets.TALL_FLAT.withLayers(List.of(new Layer("minecraft:oak_stairs",
                2))), Dimension.OVERWORLD, 0);
        EditorState east = new LayerEdits.SetState("facing", "east", TestBlocks.STAIRS).apply(stairs, OVERWORLD);
        assertEquals(new Layer("minecraft:oak_stairs", 2, Map.of("facing", "east")), east.preset().layers().get(0));
        EditorState wet = new LayerEdits.SetState("waterlogged", "true", TestBlocks.STAIRS).apply(east, OVERWORLD);
        assertEquals(Map.of("facing", "east", "waterlogged", "true"), wet.preset().layers().get(0).state());
        EditorState back = new LayerEdits.SetState("facing", "north", TestBlocks.STAIRS).apply(wet, OVERWORLD);
        assertEquals(Map.of("waterlogged", "true"), back.preset().layers().get(0).state());
        assertSame(back, new LayerEdits.SetState("facing", "up", TestBlocks.STAIRS).apply(back, OVERWORLD));
        assertEquals(new Layer("minecraft:oak_stairs", 2),
                new LayerEdits.ClearState().apply(back, OVERWORLD).preset().layers().get(0));
    }

    @Test
    void addsATwoBlockPlantWithItsUpperHalfAboveItSelected() {
        EditorState added = new LayerEdits.Insert("minecraft:tall_grass", 4, TestBlocks.TALL_GRASS)
                .apply(STONE, OVERWORLD);
        List<Layer> layers = added.preset().layers();
        assertEquals(new Layer("minecraft:tall_grass", 1), layers.get(4));
        assertEquals(new Layer("minecraft:tall_grass", 1, Map.of("half", "upper")), layers.get(5));
        assertEquals(4, added.selected());
    }
}
