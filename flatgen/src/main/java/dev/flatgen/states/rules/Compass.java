package dev.flatgen.states.rules;

import java.util.List;
import java.util.Optional;

/**
 * The compass points the chip says a layer's direction by (F34): sixteen, north first, clockwise, each with its letters
 * and its name.
 */
public final class Compass {
    /** The points in a circle. */
    public static final int POINTS = 16;
    private static final List<String> LETTERS = List.of("flatgen.state.compass.n", "flatgen.state.compass.nne",
            "flatgen.state.compass.ne", "flatgen.state.compass.ene", "flatgen.state.compass.e",
            "flatgen.state.compass.ese", "flatgen.state.compass.se", "flatgen.state.compass.sse",
            "flatgen.state.compass.s", "flatgen.state.compass.ssw", "flatgen.state.compass.sw",
            "flatgen.state.compass.wsw", "flatgen.state.compass.w", "flatgen.state.compass.wnw",
            "flatgen.state.compass.nw", "flatgen.state.compass.nnw");
    private static final List<String> NAMES = List.of("flatgen.state.facing.north", "flatgen.state.compass.nne.name",
            "flatgen.state.compass.ne.name", "flatgen.state.compass.ene.name", "flatgen.state.facing.east",
            "flatgen.state.compass.ese.name", "flatgen.state.compass.se.name", "flatgen.state.compass.sse.name",
            "flatgen.state.facing.south", "flatgen.state.compass.ssw.name", "flatgen.state.compass.sw.name",
            "flatgen.state.compass.wsw.name", "flatgen.state.facing.west", "flatgen.state.compass.wnw.name",
            "flatgen.state.compass.nw.name", "flatgen.state.compass.nnw.name");
    private static final List<String> FACINGS = List.of("north", "east", "south", "west");
    /** The point of the game's rotation 0, which faces south. */
    private static final int SOUTH = 8;

    private Compass() {
    }

    /**
     * The point a property's value faces, counted clockwise from north; none for up, down and every other property.
     */
    public static Optional<Integer> point(String property, String value) {
        if ("facing".equals(property)) {
            int facing = FACINGS.indexOf(value);
            return facing < 0 ? Optional.empty() : Optional.of(facing * POINTS / FACINGS.size());
        }
        if ("rotation".equals(property) && value.matches("\\d{1,2}") && Integer.parseInt(value) < POINTS) {
            return Optional.of((Integer.parseInt(value) + SOUTH) % POINTS);
        }
        return Optional.empty();
    }

    /** The translation key of a point's letters, as {@code NE}. */
    public static String letters(int point) {
        return LETTERS.get(point);
    }

    /** The translation key of a point's name, as {@code north-east}. */
    public static String name(int point) {
        return NAMES.get(point);
    }
}
