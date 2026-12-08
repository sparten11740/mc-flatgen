package dev.flatgen.layers.client;

import dev.flatgen.client.gui.Canvas;
import dev.flatgen.client.gui.DialogScreen;
import dev.flatgen.client.gui.Icon;
import dev.flatgen.client.gui.Look;
import dev.flatgen.client.gui.PictureButton;
import dev.flatgen.client.gui.PictureChoice;
import dev.flatgen.client.gui.StateChip;
import dev.flatgen.client.gui.TextButton;
import dev.flatgen.client.gui.TextStyle;
import dev.flatgen.client.gui.Widget;
import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.editor.client.panel.EditorContext;
import dev.flatgen.editor.rules.Edit;
import dev.flatgen.layers.rules.LayerEdits;
import dev.flatgen.mc.Biomes;
import dev.flatgen.mc.BlockSides;
import dev.flatgen.mc.BlockStates;
import dev.flatgen.mc.Names;
import dev.flatgen.preset.rules.Layer;
import dev.flatgen.states.rules.Compass;
import dev.flatgen.states.rules.Offered;
import dev.flatgen.states.rules.Unsteady;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;

/**
 * A layer's state on its card (F34): the chip beside the layer's thickness says the state in small pictures and words,
 * and opens a dialog offering each property's values as pictures of the block in that state, Advanced adding the rest
 * under the game's own names, and a way back to the block as it comes. A value the game would undo wears an amber dot,
 * its row a line saying why (F37).
 */
final class StateDialog {
    /** The dialog's width, room for six pictures in a row, its rows' labels' width, and the space between its parts. */
    private static final int WIDTH = 360;
    private static final int LABEL = 52;
    private static final int GAP = 4;
    private static final int SECTION = 8;
    /** The header's picture and its close button, and the footer's button, in GUI pixels. */
    private static final int HEADER = 22;
    private static final int CLOSE = 18;
    private static final int FOOTER = 18;
    /**
     * The amber dot on a value the game would undo, its inset from a picture's corner, how far out of a word's corner
     * it stands so as to leave the word clear, and the gap above the line saying why.
     */
    private static final int DOT = 6;
    private static final int DOT_INSET = 3;
    private static final int DOT_OUT = 2;
    private static final int NOTE_GAP = 2;

    private StateDialog() {
    }

    /**
     * How wide the layer's chip is, at most {@code most}, though never narrower than its caret; 0 when its block has no
     * row in the dialog, so it has none.
     */
    static int chipWidth(EditorContext editor, int index, int most) {
        List<StateChip.Part> parts = parts(editor, index);
        return parts.isEmpty() ? 0 : Math.max(StateChip.width(List.of(), text -> 0),
                Math.min(most, StateChip.width(parts, text -> editor.textWidth(text, TextStyle.BODY))));
    }

    /** The layer's chip in this place, opening its dialog. */
    static StateChip chip(EditorContext editor, int index, Rect place) {
        return new StateChip(place, () -> parts(editor, index), () -> layer(editor, index).hasState(),
                () -> open(editor, index),
                () -> List.of(Component.translatable("flatgen.state.chip"), Names.block(layer(editor, index).block())));
    }

    /** Selects the layer and opens its dialog. */
    private static void open(EditorContext editor, int index) {
        editor.select(index);
        Component title = Component.translatable("flatgen.state.title", Names.block(layer(editor, index).block()));
        editor.open(new DialogScreen(title, editor.screen(), WIDTH, new Content(editor, index, new HashMap<>(),
                new HashMap<>())));
    }

    /** What the chip says: the parts of {@link Offered#chip}, an arrow before a direction, a drop before water. */
    private static List<StateChip.Part> parts(EditorContext editor, int index) {
        if (index >= editor.shown().layers().size()) {
            return List.of();
        }
        Layer layer = layer(editor, index);
        return Offered.chip(BlockStates.properties(layer.block()), layer.state(), editor.advanced()).stream()
                .map(StateDialog::part).toList();
    }

    /** A part of the chip: a direction as an arrow and compass letters, water as its drop, else picture and words. */
    private static StateChip.Part part(Offered.Shown shown) {
        Optional<Integer> point = Compass.point(shown.row().name(), shown.value());
        if (point.isPresent()) {
            return new StateChip.Part(Optional.of("direction_" + point.get()),
                    Component.translatable(Compass.letters(point.get())),
                    Component.translatable(Compass.name(point.get())));
        }
        Component words = text(shown.words());
        return new StateChip.Part(icon(shown), saysItAlone(shown) ? Component.empty() : words, words);
    }

    /** Whether a part's picture says it without words on the chip, as water's drop does. */
    private static boolean saysItAlone(Offered.Shown shown) {
        return "waterlogged".equals(shown.row().name()) && "true".equals(shown.value());
    }

    private static Optional<String> icon(Offered.Shown shown) {
        return switch (shown.row().name() + "=" + shown.value()) {
            case "facing=up" -> Optional.of("arrow_up");
            case "facing=down" -> Optional.of("arrow_down");
            case "waterlogged=true" -> Optional.of("drop");
            default -> Optional.empty();
        };
    }

    /** Words as the player reads them. */
    static Component text(Offered.Words words) {
        if (words.key().isEmpty()) {
            return Component.literal(words.text());
        }
        return words.text().isEmpty() ? Component.translatable(words.key().get())
                : Component.translatable(words.key().get(), words.text());
    }

    private static Layer layer(EditorContext editor, int index) {
        return editor.shown().layers().get(index);
    }

    /** Which of a row's values won't hold is kept by the row and the layers it was worked out for. */
    private record Marks(String row, List<Layer> layers) {
    }

    /**
     * The dialog's parts: its header, the block in its state with its name and what the dialog is for; a row for
     * each property, its values as choices that wrap, under them why the marked ones won't hold; and the way back to
     * the block as it comes. Which rows are pictured is kept, as is which values won't hold, by the row and layers.
     */
    private record Content(EditorContext editor, int index, Map<String, Boolean> pictured,
            Map<Marks, Map<String, Unsteady.Mark>> marks) implements DialogScreen.Content {
        @Override
        public int height(int width) {
            int rows = 0;
            for (Offered.Row row : rows()) {
                rows += rowHeight(row, width) + GAP;
            }
            return HEADER + SECTION + rows + SECTION + FOOTER;
        }

        @Override
        public List<Widget> at(Rect place, Runnable close) {
            List<Widget> widgets = new ArrayList<>(header(place, close));
            int y = place.y() + HEADER + SECTION;
            for (Offered.Row row : rows()) {
                widgets.addAll(row(row, new Rect(place.x(), y, place.width(), rowHeight(row, place.width()))));
                y += rowHeight(row, place.width()) + GAP;
            }
            Rect line = new Rect(place.x(), y + SECTION / 2 - 1, place.width(), 1);
            widgets.add((canvas, mouseX, mouseY) -> canvas.fill(line, Look.DIVIDER));
            Component back = Component.translatable("flatgen.state.reset");
            Icon undo = Icon.line("undo");
            Rect reset = new Rect(place.x(), y + SECTION, TextButton.width(undo, editor.textWidth(back)), FOOTER);
            widgets.add(new TextButton(undo, () -> back, reset, () -> act(new LayerEdits.ClearState()),
                    () -> layer().hasState(), () -> List.of(back)));
            return widgets;
        }

        private List<Widget> header(Rect place, Runnable close) {
            Rect picture = new Rect(place.x(), place.y(), HEADER, HEADER);
            int textX = picture.right() + GAP + 2;
            Rect name = new Rect(textX, place.y() + 1, place.width() - HEADER - CLOSE - 2 * GAP, HEADER / 2);
            Rect about = new Rect(textX, name.bottom(), name.width(), HEADER / 2);
            Rect closing = new Rect(place.right() - CLOSE, place.y() + (HEADER - CLOSE) / 2, CLOSE, CLOSE);
            return List.of((canvas, mouseX, mouseY) -> drawBlock(canvas, layer().state(), picture),
                    (canvas, mouseX, mouseY) -> canvas.text(canvas.fitted(Names.block(layer().block()), name.width(),
                            TextStyle.STRONG), name.x(), TextStyle.STRONG.top(name.y(), name.height()), Look.TEXT,
                            TextStyle.STRONG),
                    (canvas, mouseX, mouseY) -> canvas.text(canvas.fitted(Component.translatable(
                            "flatgen.state.subtitle"), about.width(), TextStyle.BODY), about.x(),
                            TextStyle.BODY.top(about.y(), about.height()), Look.MUTED),
                    new PictureButton(Icon.line("cross"), closing, close,
                            () -> List.of(Component.translatable("flatgen.state.close"))));
        }

        /**
         * A row: its label, then its values as choices, wrapping to further lines where they run past the row, each
         * marked where it won't hold, and under them why.
         */
        private List<Widget> row(Offered.Row row, Rect area) {
            Component label = text(Offered.label(row));
            List<Widget> widgets = new ArrayList<>();
            int top = area.y() + (choiceHeight(row) - TextStyle.BODY.lineHeight()) / 2;
            widgets.add((canvas, mouseX, mouseY) -> canvas.text(canvas.fitted(label, LABEL, TextStyle.BODY), area.x(),
                    top, Look.MUTED));
            int left = area.x() + LABEL + GAP;
            int x = left;
            int y = area.y();
            for (String value : row.values()) {
                int width = choiceWidth(row, value);
                if (x > left && x + width > area.right()) {
                    x = left;
                    y += choiceHeight(row) + GAP;
                }
                Rect place = new Rect(x, y, width, choiceHeight(row));
                widgets.add(choice(row, value, label, place));
                Rect dot = pictured(row) ? new Rect(place.right() - DOT_INSET - DOT, place.y() + DOT_INSET, DOT, DOT)
                        : new Rect(place.right() + DOT_OUT - DOT, place.y() - DOT_OUT, DOT, DOT);
                widgets.add((canvas, mouseX, mouseY) -> drawDot(canvas, row, value, dot));
                x += width + GAP;
            }
            Rect note = new Rect(left, y + choiceHeight(row) + NOTE_GAP, area.right() - left,
                    TextStyle.BODY.lineHeight());
            widgets.add((canvas, mouseX, mouseY) -> drawNote(canvas, row, note));
            return widgets;
        }

        private void drawDot(Canvas canvas, Offered.Row row, String value, Rect dot) {
            if (unsteady(row).containsKey(value)) {
                canvas.sprite(Look.WARNING_DOT, dot);
            }
        }

        /** Why the row's marked values won't hold, as the first of them says. */
        private void drawNote(Canvas canvas, Offered.Row row, Rect note) {
            unsteady(row).values().stream().findFirst().ifPresent(mark -> canvas.text(canvas.fitted(words(mark, row),
                    note.width(), TextStyle.BODY), note.x(), note.y(), Look.WARNING_TEXT));
        }

        private Component words(Unsteady.Mark mark, Offered.Row row) {
            return LayerHolds.rowWords(mark, row, editor.shown().layers(), index);
        }

        /** The row's values that won't hold, with why: none where none of them would (F37). */
        private Map<String, Unsteady.Mark> unsteady(Offered.Row row) {
            List<Layer> layers = editor.shown().layers();
            return marks.computeIfAbsent(new Marks(row.name(), layers), key -> marked(row, layers));
        }

        private Map<String, Unsteady.Mark> marked(Offered.Row row, List<Layer> layers) {
            Map<String, Unsteady.Around> byValue = new LinkedHashMap<>();
            for (String value : row.values()) {
                byValue.put(value, LayerHolds.around(layers, index, row.name(), value));
            }
            return Unsteady.marked(byValue);
        }

        private Widget choice(Offered.Row row, String value, Component label, Rect place) {
            Component word = text(Offered.value(row, value));
            Runnable choose = () -> act(new LayerEdits.SetState(row.name(), value,
                    BlockStates.properties(layer().block())));
            BooleanSupplier chosen = () -> value.equals(BlockStates.properties(layer().block())
                    .whole(layer().state()).get(row.name()));
            Supplier<List<Component>> tip = () -> Stream.concat(Stream.of(Component.empty().append(label)
                    .append(": ").append(word)), Optional.ofNullable(unsteady(row).get(value))
                    .map(mark -> words(mark, row)).stream()).toList();
            if (!pictured(row)) {
                return PictureChoice.word(word, place, chosen, choose, tip);
            }
            return PictureChoice.of((canvas, area) -> drawBlock(canvas, with(row.name(), value), area), word, place,
                    chosen, choose, tip);
        }

        private void drawBlock(Canvas canvas, Map<String, String> state, Rect area) {
            Layer layer = layer();
            canvas.blockPicture(layer.block(), BlockStates.properties(layer.block()).whole(state), Biomes.DEFAULT_WATER,
                    area);
        }

        /** The layer's state with one property set so. */
        private Map<String, String> with(String property, String value) {
            Map<String, String> state = new TreeMap<>(layer().state());
            state.put(property, value);
            return state;
        }

        private int rowHeight(Offered.Row row, int width) {
            int left = LABEL + GAP;
            int x = left;
            int lines = 1;
            for (String value : row.values()) {
                int choice = choiceWidth(row, value);
                if (x > left && x + choice > width) {
                    lines++;
                    x = left;
                }
                x += choice + GAP;
            }
            int note = unsteady(row).isEmpty() ? 0 : NOTE_GAP + TextStyle.BODY.lineHeight();
            return lines * choiceHeight(row) + (lines - 1) * GAP + note;
        }

        private int choiceWidth(Offered.Row row, String value) {
            return pictured(row) ? PictureChoice.WIDTH
                    : PictureChoice.wordWidth(editor.textWidth(text(Offered.value(row, value))));
        }

        private int choiceHeight(Offered.Row row) {
            return pictured(row) ? PictureChoice.HEIGHT : PictureChoice.WORD_HEIGHT;
        }

        /** Whether the row's values show as pictures of the block, as they do where they make it look different. */
        private boolean pictured(Offered.Row row) {
            String block = layer().block();
            return pictured.computeIfAbsent(block + "#" + row.name(),
                    key -> BlockSides.looksDiffer(block, row.name(), row.values()));
        }

        private List<Offered.Row> rows() {
            return Offered.rows(BlockStates.properties(layer().block()), editor.advanced());
        }

        private Layer layer() {
            return editor.shown().layers().get(index);
        }

        /** Selects the layer and makes the edit on it. */
        private void act(Edit edit) {
            editor.select(index);
            editor.apply(edit);
        }
    }
}
