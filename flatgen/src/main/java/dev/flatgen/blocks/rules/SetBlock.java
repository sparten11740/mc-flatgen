package dev.flatgen.blocks.rules;

import dev.flatgen.editor.rules.Edit;
import dev.flatgen.editor.rules.EditorState;
import dev.flatgen.editor.rules.World;
import dev.flatgen.preset.rules.Layer;
import dev.flatgen.states.rules.BlockProperties;
import dev.flatgen.states.rules.Offered;
import java.util.ArrayList;
import java.util.List;

/**
 * Makes the selected layer of another block, keeping its depth and each property of its state the new block takes with
 * that value, as stairs facing east become stone stairs facing east (F34). A two-block plant makes the layer its lower
 * half, one block deep, and brings its upper half along, a layer of its own above, where the world has room.
 *
 * @param block      the block's id
 * @param properties the new block's properties
 */
public record SetBlock(String block, BlockProperties properties) implements Edit {
    /** Makes the selected layer of a block whose properties are not known, so it keeps no state. */
    public SetBlock(String block) {
        this(block, BlockProperties.NONE);
    }

    @Override
    public EditorState apply(EditorState state, World world) {
        if (state.selected() < 0) {
            return state;
        }
        Layer old = state.layers().get(state.selected());
        List<Layer> layers = new ArrayList<>(state.layers());
        if (!Offered.isTwoBlock(properties)) {
            layers.set(state.selected(), new Layer(block, old.height(), properties.kept(old.state())));
            return state.withLayers(layers, state.selected());
        }
        Layer upper = new Layer(block, 1, Offered.half(properties, Offered.UPPER));
        boolean hasUpper = state.selected() + 1 < layers.size() && layers.get(state.selected() + 1).equals(upper);
        layers.set(state.selected(), new Layer(block, 1, Offered.half(properties, Offered.LOWER)));
        if (!hasUpper && state.height() - old.height() + 2 <= world.height()) {
            layers.add(state.selected() + 1, upper);
        }
        return state.withLayers(layers, state.selected());
    }
}
