package dev.flatgen.states.rules;

import dev.flatgen.preset.rules.Layer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A layer the game undoes (F37): superflat writes its blocks without the checks a placed block makes, and the game
 * makes them once a block next to them changes, breaking a block that can't stay or changing a property, the blocks
 * beside it following one after another.
 */
public final class Unsteady {
    private Unsteady() {
    }

    /**
     * What the game makes of a row of a layer's blocks once a block next to them changes.
     *
     * @param broken  whether the block gives way to air or a fluid
     * @param onBelow whether it gives way for the block below it, as it would stay on grass, farmland or sand
     * @param state   its properties as the game leaves them, all of them, where it stays
     */
    public record Outcome(boolean broken, boolean onBelow, Map<String, String> state) {
        public Outcome {
            state = Map.copyOf(state);
        }

        /** A block that gives way. */
        public static Outcome breaks(boolean onBelow) {
            return new Outcome(true, onBelow, Map.of());
        }

        /** A block that stays, its properties as the game leaves them. */
        public static Outcome stays(Map<String, String> state) {
            return new Outcome(false, false, state);
        }
    }

    /** How a layer is undone. */
    public enum Kind {
        /** Its blocks break. */
        BREAKS,
        /** One of its properties becomes another value. */
        BECOMES
    }

    /**
     * Why a layer won't hold.
     *
     * @param kind    how it is undone
     * @param on      the block it can't stay on, where it breaks for the block below it
     * @param becomes the property and the value it becomes, where one does
     */
    public record Reason(Kind kind, Optional<String> on, Optional<Offered.Shown> becomes) {
    }

    /**
     * Why a layer won't hold, from the game's outcomes for its rows, its lowest first: the first row's reason, a row's
     * block below being the layer under it for the lowest, its own block for the rest; none where every row holds.
     */
    public static Optional<Reason> of(List<Outcome> rows, Layer layer, Optional<Layer> below,
            BlockProperties properties) {
        for (int row = 0; row < rows.size(); row++) {
            Optional<String> under = row == 0 ? below.map(Layer::block) : Optional.of(layer.block());
            Optional<Reason> reason = of(rows.get(row), under, layer.state(), properties);
            if (reason.isPresent()) {
                return reason;
            }
        }
        return Optional.empty();
    }

    /** Whose layer a value of a layer's property undoes: the layer's own, or the one above or below it. */
    public enum Side {
        /** The layer whose property it is. */
        OWN,
        /** The layer above it. */
        ABOVE,
        /** The layer below it. */
        BELOW
    }

    /**
     * Why a value of a layer's property won't hold, and whose layer it undoes.
     *
     * @param reason why that layer won't hold
     * @param side   whose layer it is
     */
    public record Mark(Reason reason, Side side) {
    }

    /**
     * Why the layer, and the layers above and below it, won't hold with a value of one of the layer's properties.
     *
     * @param own   the layer's reason
     * @param above the reason of the layer above it
     * @param below the reason of the layer below it
     */
    public record Around(Optional<Reason> own, Optional<Reason> above, Optional<Reason> below) {
        Optional<Reason> of(Side side) {
            return switch (side) {
                case OWN -> own;
                case ABOVE -> above;
                case BELOW -> below;
            };
        }
    }

    /**
     * The values of a row of the dialog that won't hold, with why, in the row's order: for each layer, the layer's own
     * first, the values it won't hold with where it holds with others of the row, as otherwise the row isn't why.
     */
    public static Map<String, Mark> marked(Map<String, Around> byValue) {
        Map<String, Mark> marks = new LinkedHashMap<>();
        for (Side side : Side.values()) {
            List<String> failing = byValue.keySet().stream().filter(value -> byValue.get(value).of(side).isPresent())
                    .toList();
            if (failing.size() < byValue.size()) {
                failing.forEach(value -> marks.putIfAbsent(value, new Mark(byValue.get(value).of(side).get(), side)));
            }
        }
        Map<String, Mark> inOrder = new LinkedHashMap<>();
        byValue.keySet().stream().filter(marks::containsKey).forEach(value -> inOrder.put(value, marks.get(value)));
        return inOrder;
    }

    private static Optional<Reason> of(Outcome outcome, Optional<String> under, Map<String, String> chosen,
            BlockProperties properties) {
        if (outcome.broken()) {
            return Optional.of(new Reason(Kind.BREAKS, outcome.onBelow() ? under : Optional.empty(),
                    Optional.empty()));
        }
        Map<String, String> whole = properties.whole(chosen);
        for (Offered.Row row : counted(properties, chosen)) {
            String after = outcome.state().get(row.name());
            if (after != null && !after.equals(whole.get(row.name()))) {
                return Optional.of(new Reason(Kind.BECOMES, Optional.empty(),
                        Optional.of(new Offered.Shown(row, after))));
            }
        }
        return Optional.empty();
    }

    /**
     * The rows a change counts in: those the editor offers, then the others the player set, in the block's order; not
     * one the game works out itself, as a fence joining the fences beside it.
     */
    private static List<Offered.Row> counted(BlockProperties properties, Map<String, String> chosen) {
        List<Offered.Row> rows = new ArrayList<>(Offered.rows(properties, false));
        for (Map.Entry<String, List<String>> property : properties.values().entrySet()) {
            if (chosen.containsKey(property.getKey()) && !Offered.NAMES.contains(property.getKey())) {
                rows.add(new Offered.Row(property.getKey(), property.getValue(), false));
            }
        }
        return rows;
    }
}
