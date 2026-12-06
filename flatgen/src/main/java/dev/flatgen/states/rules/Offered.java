package dev.flatgen.states.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What the editor offers of a layer's block state (F34): the properties a player picks by picture, by name, so that
 * modded blocks reusing them get them too, each a row of the popover with its label and its values' words, and the
 * chip's words for a state. The rest only Advanced shows, under the game's own names. The halves of a two-block plant
 * are Flatgen's to keep, so neither shows them.
 */
public final class Offered {
    /** The properties offered, in the popover's order. */
    public static final List<String> NAMES = List.of("facing", "axis", "half", "type", "waterlogged", "layers", "age",
            "rotation", "bites", "candles", "pickles");
    /** The property a two-block plant's halves are told apart by, and the halves. */
    public static final String HALF = "half";
    public static final String LOWER = "lower";
    public static final String UPPER = "upper";

    private Offered() {
    }

    /**
     * A row of the popover.
     *
     * @param name    the property's name
     * @param values  its values, in the block's order
     * @param offered whether it is one the editor offers, rather than one Advanced shows under the game's own name
     */
    public record Row(String name, List<String> values, boolean offered) {
        public Row {
            values = List.copyOf(values);
        }
    }

    /**
     * Words to show: a translation key, taking the text as its one argument, or the text itself.
     *
     * @param key  the translation key, if the words are translated
     * @param text the text without a key, or the argument the translation takes
     */
    public record Words(Optional<String> key, String text) {
        static Words literal(String text) {
            return new Words(Optional.empty(), text);
        }

        static Words translated(String key) {
            return new Words(Optional.of(key), "");
        }

        static Words translated(String key, String argument) {
            return new Words(Optional.of(key), argument);
        }
    }

    /**
     * A property's value as the chip shows it.
     *
     * @param row   the property's row
     * @param value its value
     */
    public record Shown(Row row, String value) {
        /** The value's words. */
        public Words words() {
            return Offered.value(row, value);
        }
    }

    /** Whether a block stands in two halves, a lower and an upper, as tall grass and doors do. */
    public static boolean isTwoBlock(BlockProperties properties) {
        return properties.values().getOrDefault(HALF, List.of()).containsAll(List.of(LOWER, UPPER));
    }

    /** The state of a two-block plant's half, as a layer keeps it; none for another block. */
    public static Map<String, String> half(BlockProperties properties, String half) {
        return isTwoBlock(properties) ? properties.kept(Map.of(HALF, half)) : Map.of();
    }

    /**
     * The popover's rows for a block: the properties offered, in their order, then in Advanced the rest, in the block's
     * order; a two-block plant's halves in neither.
     */
    public static List<Row> rows(BlockProperties properties, boolean advanced) {
        List<Row> rows = new ArrayList<>();
        for (String name : NAMES) {
            if (properties.values().containsKey(name) && shown(properties, name)) {
                rows.add(new Row(name, properties.values().get(name), true));
            }
        }
        if (advanced) {
            properties.values().forEach((name, values) -> addAdvanced(rows, properties, name, values));
        }
        return rows;
    }

    /** A row's label: the property's own name, written as a label, for a row the editor doesn't offer. */
    public static Words label(Row row) {
        if (!row.offered()) {
            String name = row.name().replace('_', ' ');
            return Words.literal(Character.toUpperCase(name.charAt(0)) + name.substring(1));
        }
        return Words.translated(switch (row.name()) {
            case "facing" -> "flatgen.state.facing";
            case "axis" -> "flatgen.state.axis";
            case "half" -> "flatgen.state.half";
            case "type" -> isHalves(row.values()) ? "flatgen.state.half" : "flatgen.state.type";
            case "waterlogged" -> "flatgen.state.water";
            case "layers" -> "flatgen.state.layers";
            case "age" -> "flatgen.state.age";
            case "rotation" -> "flatgen.state.rotation";
            case "bites" -> "flatgen.state.bites";
            default -> "flatgen.state.count";
        });
    }

    /** A value's words in a row: the editor's own for a property offered, the game's value itself otherwise. */
    public static Words value(Row row, String value) {
        if (!row.offered()) {
            return Words.literal(value);
        }
        return switch (row.name()) {
            case "facing" -> facing(value);
            case "axis" -> axis(value);
            case "half", "type" -> half(value);
            case "waterlogged" -> Words.translated("true".equals(value) ? "flatgen.state.water.in"
                    : "flatgen.state.water.dry");
            case "layers" -> Words.translated("flatgen.state.layers.value", value);
            case "age" -> Words.translated("flatgen.state.age.value", stage(value));
            default -> Words.literal(value);
        };
    }

    /**
     * What the chip shows of a layer's state: the first property of its rows, as the state has it, then each other one
     * whose value differs from the block's as it comes, Advanced's among them in Advanced; nothing for a block without
     * a row.
     */
    public static List<Shown> chip(BlockProperties properties, Map<String, String> state, boolean advanced) {
        List<Row> rows = rows(properties, advanced);
        Map<String, String> whole = properties.whole(state);
        List<Shown> shown = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            String value = whole.get(rows.get(index).name());
            if (index == 0 || !value.equals(properties.defaults().get(rows.get(index).name()))) {
                shown.add(new Shown(rows.get(index), value));
            }
        }
        return shown;
    }

    private static void addAdvanced(List<Row> rows, BlockProperties properties, String name, List<String> values) {
        if (!NAMES.contains(name) && shown(properties, name)) {
            rows.add(new Row(name, values, false));
        }
    }

    private static boolean shown(BlockProperties properties, String name) {
        return !(name.equals(HALF) && isTwoBlock(properties));
    }

    private static boolean isHalves(List<String> values) {
        return values.containsAll(List.of("bottom", "top"));
    }

    private static Words facing(String value) {
        return switch (value) {
            case "north" -> Words.translated("flatgen.state.facing.north");
            case "east" -> Words.translated("flatgen.state.facing.east");
            case "south" -> Words.translated("flatgen.state.facing.south");
            case "west" -> Words.translated("flatgen.state.facing.west");
            case "up" -> Words.translated("flatgen.state.facing.up");
            case "down" -> Words.translated("flatgen.state.facing.down");
            default -> Words.literal(value);
        };
    }

    private static Words axis(String value) {
        return switch (value) {
            case "x" -> Words.translated("flatgen.state.axis.x");
            case "y" -> Words.translated("flatgen.state.axis.y");
            case "z" -> Words.translated("flatgen.state.axis.z");
            default -> Words.literal(value);
        };
    }

    private static Words half(String value) {
        return switch (value) {
            case "bottom" -> Words.translated("flatgen.state.half.bottom");
            case "top" -> Words.translated("flatgen.state.half.top");
            case "double" -> Words.translated("flatgen.state.half.double");
            default -> Words.literal(value);
        };
    }

    /** A crop's growth as the player counts it, from 1. */
    private static String stage(String age) {
        try {
            return Integer.toString(Integer.parseInt(age) + 1);
        } catch (NumberFormatException notNumber) {
            return age;
        }
    }
}
