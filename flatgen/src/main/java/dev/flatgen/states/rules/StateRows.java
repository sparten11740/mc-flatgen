package dev.flatgen.states.rules;

import dev.flatgen.preset.rules.Layer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Stated layers as the game's superflat settings keep them (F34): each of their block rows is cave air there, which a
 * fill feature of the world's data pack fills with the block in its state; read back, those rows are layers again.
 */
public final class StateRows {
    /** What a stated row is in the game's settings: air to a fill feature, but not the air of the void world. */
    public static final String STAND_IN = "minecraft:cave_air";

    private StateRows() {
    }

    /**
     * A stated block row.
     *
     * @param row   its place from the bottom of the stack, the bottom row 0
     * @param block the block's id
     * @param state the block's properties: those the player set, or, read back, those that differ from its defaults
     */
    public record Fill(int row, String block, Map<String, String> state) {
        public Fill {
            state = Map.copyOf(state);
        }

        /** The fill without the properties that have their default value, as the game hands back a whole state. */
        public Fill withoutDefaults(Map<String, String> defaults) {
            Map<String, String> set = new TreeMap<>(state);
            set.entrySet().removeIf(property -> property.getValue().equals(defaults.get(property.getKey())));
            return new Fill(row, block, set);
        }
    }

    /** The layers with each stated one made stand-in rows as deep. */
    public static List<Layer> standIns(List<Layer> layers) {
        return layers.stream().map(layer -> layer.hasState() ? new Layer(STAND_IN, layer.height()) : layer).toList();
    }

    /** The fills of the stated layers' rows, bottom first. */
    public static List<Fill> fills(List<Layer> layers) {
        List<Fill> fills = new ArrayList<>();
        int bottom = 0;
        for (Layer layer : layers) {
            fills.addAll(fills(layer, bottom));
            bottom += layer.height();
        }
        return fills;
    }

    /**
     * The layers stand-in rows stood for, by the fills found for them: a run of rows filled alike is one layer again,
     * and a stand-in row nothing fills stays one, as the world would have air there.
     */
    public static List<Layer> restored(List<Layer> layers, List<Fill> fills) {
        Map<Integer, Fill> byRow = fills.stream()
                .collect(Collectors.toMap(Fill::row, Function.identity(), (first, second) -> first));
        List<Layer> restored = new ArrayList<>();
        int bottom = 0;
        for (Layer layer : layers) {
            restored.addAll(layer.block().equals(STAND_IN) ? filled(layer.height(), bottom, byRow) : List.of(layer));
            bottom += layer.height();
        }
        return restored;
    }

    private static List<Fill> fills(Layer layer, int bottom) {
        if (!layer.hasState()) {
            return List.of();
        }
        return IntStream.range(bottom, bottom + layer.height())
                .mapToObj(row -> new Fill(row, layer.block(), layer.state())).toList();
    }

    private static List<Layer> filled(int height, int bottom, Map<Integer, Fill> byRow) {
        List<Layer> layers = new ArrayList<>();
        IntStream.range(bottom, bottom + height).mapToObj(row -> Optional.ofNullable(byRow.get(row))
                .map(fill -> new Layer(fill.block(), 1, fill.state())).orElse(new Layer(STAND_IN, 1)))
                .forEach(row -> append(layers, row));
        return layers;
    }

    /** Adds a row, making the last layer a block deeper when it is of the same block in the same state. */
    private static void append(List<Layer> layers, Layer row) {
        int last = layers.size() - 1;
        if (last >= 0 && layers.get(last).block().equals(row.block()) && layers.get(last).state().equals(row.state())) {
            layers.set(last, layers.get(last).withHeight(layers.get(last).height() + 1));
        } else {
            layers.add(row);
        }
    }
}
