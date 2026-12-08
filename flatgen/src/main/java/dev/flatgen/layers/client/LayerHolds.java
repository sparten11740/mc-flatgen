package dev.flatgen.layers.client;

import dev.flatgen.mc.BlockStates;
import dev.flatgen.mc.BlockUpdates;
import dev.flatgen.mc.Names;
import dev.flatgen.preset.rules.Layer;
import dev.flatgen.states.rules.Offered;
import dev.flatgen.states.rules.Unsteady;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.network.chat.Component;

/**
 * Layers the game undoes (F37) as the editor tells of them: whether each won't hold, why a value of a layer's property
 * won't, and the words for the sign on its card and for the line under a row of its dialog.
 */
public final class LayerHolds {
    private LayerHolds() {
    }

    /** Whether each layer won't hold, bottom first, for the editor to lay the cards out again when that changes. */
    public static List<Boolean> unsteady(List<Layer> layers) {
        return IntStream.range(0, layers.size()).mapToObj(index -> BlockUpdates.reason(layers, index).isPresent())
                .toList();
    }

    /** Why the layer, and the layers above and below it, won't hold with a value of one of the layer's properties. */
    static Unsteady.Around around(List<Layer> layers, int index, String property, String value) {
        Layer layer = layers.get(index);
        List<Layer> changed = new ArrayList<>(layers);
        changed.set(index, new Layer(layer.block(), layer.height(),
                BlockStates.properties(layer.block()).with(layer.state(), property, value)));
        return new Unsteady.Around(BlockUpdates.reason(changed, index), neighbour(changed, index + 1),
                neighbour(changed, index - 1));
    }

    private static Optional<Unsteady.Reason> neighbour(List<Layer> layers, int index) {
        return index >= 0 && index < layers.size() ? BlockUpdates.reason(layers, index) : Optional.empty();
    }

    /**
     * The sign's words on the card of a layer of this block: that it is unstable, why, and what an adjoining block
     * changing sets off.
     */
    static List<Component> words(Unsteady.Reason reason, String block) {
        Component title = Component.translatable("flatgen.unsteady.title");
        Component name = Names.block(block);
        if (reason.becomes().isPresent()) {
            return List.of(title, Component.translatable("flatgen.unsteady.cannot_stay", name),
                    Component.translatable("flatgen.unsteady.follow_turns",
                            StateDialog.text(reason.becomes().get().words())));
        }
        Component why = reason.on().map(on -> Component.translatable("flatgen.unsteady.breaks_on", name,
                Names.block(on))).orElseGet(() -> Component.translatable("flatgen.unsteady.breaks", name));
        return List.of(title, why, Component.translatable("flatgen.unsteady.follow"));
    }

    /** The line under a row of the layer's dialog saying why a value marked so won't hold. */
    static Component rowWords(Unsteady.Mark mark, Offered.Row row, List<Layer> layers, int index) {
        return switch (mark.side()) {
            case OWN -> ownWords(mark.reason(), row);
            case ABOVE -> neighbourWords(mark.reason(), layers.get(index + 1), true);
            case BELOW -> neighbourWords(mark.reason(), layers.get(index - 1), false);
        };
    }

    /** The layer's own: what it becomes, naming the property where it isn't the row's, or that it breaks. */
    private static Component ownWords(Unsteady.Reason reason, Offered.Row row) {
        Optional<Offered.Shown> becomes = reason.becomes();
        if (becomes.isPresent() && !becomes.get().row().name().equals(row.name())) {
            return turns(becomes.get());
        }
        return becomes.map(shown -> Component.translatable("flatgen.unsteady.row_becomes",
                StateDialog.text(shown.words())))
                .orElseGet(() -> Component.translatable("flatgen.unsteady.row_breaks"));
    }

    private static Component neighbourWords(Unsteady.Reason reason, Layer neighbour, boolean above) {
        boolean breaks = reason.kind() == Unsteady.Kind.BREAKS;
        String key;
        if (above) {
            key = breaks ? "flatgen.unsteady.row_above_breaks" : "flatgen.unsteady.row_above_changes";
        } else {
            key = breaks ? "flatgen.unsteady.row_below_breaks" : "flatgen.unsteady.row_below_changes";
        }
        return Component.translatable(key, Names.block(neighbour.block()));
    }

    /** What a property turns into, naming it, and when. */
    private static Component turns(Offered.Shown becomes) {
        return Component.translatable("flatgen.unsteady.becomes", StateDialog.text(Offered.label(becomes.row())),
                StateDialog.text(becomes.words()));
    }
}
