package dev.flatgen.preset.rules;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * One layer of a superflat world.
 *
 * @param block  the layer's block, an id such as {@code minecraft:stone}
 * @param height how many blocks deep it is, at least one
 * @param state  the block's properties the player set, by name, such as {@code facing=east}; the block's own defaults
 *               for the rest, so none for a plain layer
 */
public record Layer(String block, int height, Map<String, String> state) {
    public Layer {
        if (height < 1) {
            throw new IllegalArgumentException("a layer is at least one block deep, not " + height);
        }
        state = Collections.unmodifiableMap(new TreeMap<>(state));
    }

    /** A layer of the block as it is by default. */
    public Layer(String block, int height) {
        this(block, height, Map.of());
    }

    /** The same layer this many blocks deep. */
    public Layer withHeight(int newHeight) {
        return new Layer(block, newHeight, state);
    }

    /** Whether the player set any of the block's properties. */
    public boolean hasState() {
        return !state.isEmpty();
    }

    /** How many blocks tall these layers are together. */
    public static int total(List<Layer> layers) {
        return layers.stream().mapToInt(Layer::height).sum();
    }
}
