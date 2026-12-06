package dev.flatgen.client.gui;

import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.pictures.rules.Picture;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * A picture 16 GUI pixels tall that a widget shows beside or in place of words: an item, a block or a texture, square,
 * or a few pictures in a row, wider.
 */
@FunctionalInterface
public interface Icon {
    /** The size of an icon, in GUI pixels. */
    int SIZE = 16;
    /** Something the game lacks or cannot read: the game's own missing texture, purple and black. */
    Icon MISSING = own("missing");
    /** Back to where the player came from, keeping what was done: a left arrow. */
    Icon BACK = line("arrow_left");
    /** A datapack: the game's bundle. */
    Icon DATAPACK = item("minecraft:bundle");
    /** Flatgen itself: its icon, a slab of flat world. */
    Icon FLATGEN = texture("flatgen:icon.png");

    /** How far the next picture of a row starts after one, in GUI pixels, the line drawings' insets overlapping. */
    int ROW_STEP = 12;

    /** Draws the picture with its top left corner here. */
    void draw(Canvas canvas, int x, int y);

    /** How wide the picture is, in GUI pixels: an icon's size, more for a row. */
    default int width() {
        return SIZE;
    }

    /** A thing going onto the clipboard as text: its picture, an arrow and the clipboard, as copying a code. */
    static Icon toClipboard(Icon thing) {
        return inRow(List.of(thing, line("arrow_right"), line("clipboard")));
    }

    /** A thing made from text on the clipboard: the clipboard, an arrow and its picture, as pasting a code. */
    static Icon fromClipboard(Icon thing) {
        return inRow(List.of(line("clipboard"), line("arrow_right"), thing));
    }

    /** These pictures side by side, left to right, as one picture, such as a stack, an arrow and the clipboard. */
    static Icon inRow(List<Icon> parts) {
        return new Row(List.copyOf(parts));
    }

    /**
     * Pictures side by side as one.
     *
     * @param parts the pictures, left to right
     */
    record Row(List<Icon> parts) implements Icon {
        @Override
        public void draw(Canvas canvas, int x, int y) {
            for (int index = 0; index < parts.size(); index++) {
                parts.get(index).draw(canvas, x + index * ROW_STEP, y);
            }
        }

        @Override
        public int width() {
            return SIZE + ROW_STEP * Math.max(0, parts.size() - 1);
        }
    }

    /** An item's picture, by its id, such as {@code minecraft:clock}. */
    static Icon item(String id) {
        return (canvas, x, y) -> canvas.itemIcon(id, x, y);
    }

    /** A block's picture, by its id: its item, or its side when it has none. */
    static Icon block(String id) {
        return (canvas, x, y) -> canvas.blockIcon(id, x, y);
    }

    /**
     * This picture with a small "no" sign, a red ring and slash, at its bottom right corner where an item's count goes:
     * what it shows does not happen, while the picture stays as clear as the others.
     */
    static Icon struck(Icon icon) {
        return (canvas, x, y) -> drawStruck(icon, canvas, x, y);
    }

    private static void drawStruck(Icon icon, Canvas canvas, int x, int y) {
        icon.draw(canvas, x, y);
        drawMark(canvas, "no", x, y);
    }

    /** This picture with one of the look's line drawings small at its bottom right corner, such as an up arrow. */
    static Icon marked(Icon icon, String line) {
        return (canvas, x, y) -> drawMarked(icon, line, canvas, x, y);
    }

    private static void drawMarked(Icon icon, String line, Canvas canvas, int x, int y) {
        icon.draw(canvas, x, y);
        drawMark(canvas, line, x, y);
    }

    /** A line drawing small on a dark pill at an icon's bottom right corner, over what is drawn there. */
    private static void drawMark(Canvas canvas, String line, int x, int y) {
        Rect mark = new Rect(x + SIZE - MARK, y + SIZE - MARK, MARK, MARK);
        canvas.markOver(Look.COUNT, mark);
        canvas.markOver(Look.icon(line), mark);
    }

    /** A sprite of the game's GUI atlas, by its id, such as {@code flatgen:icon/undo}. */
    static Icon sprite(String id) {
        return (canvas, x, y) -> canvas.sprite(id, x, y);
    }

    /** The size of a mark at a picture's corner, such as the "no" sign or an arrow, in GUI pixels. */
    int MARK = 9;

    /**
     * How far a line drawing sits inside an icon's square, in GUI pixels, so that its ink is about as tall as the
     * capitals of the text beside it (F35).
     */
    int LINE_INSET = 4;

    /** How far the picture's visible part sits inside its square, in GUI pixels: a line drawing's inset, else none. */
    default int inset() {
        return 0;
    }

    /** One of {@link Look}'s line drawings, by its name, such as {@code undo}, in the middle of an icon's square. */
    static Icon line(String name) {
        return new Line(Look.icon(name));
    }

    /**
     * A line drawing in the middle of an icon's square.
     *
     * @param sprite its sprite
     */
    record Line(String sprite) implements Icon {
        @Override
        public void draw(Canvas canvas, int x, int y) {
            canvas.sprite(sprite, new Rect(x + LINE_INSET, y + LINE_INSET, SIZE - 2 * LINE_INSET,
                    SIZE - 2 * LINE_INSET));
        }

        @Override
        public int inset() {
            return LINE_INSET;
        }
    }

    /** One of Flatgen's own pictures, by its name in {@code textures/gui/sprites/icon/}, such as {@code undo}. */
    static Icon own(String name) {
        return sprite(ownSprite(name));
    }

    /** The sprite of one of Flatgen's own pictures, to draw larger than an icon, as an empty state's picture. */
    static String ownSprite(String name) {
        return "flatgen:icon/" + name;
    }

    /**
     * Up to four pictures, each drawn in a quarter of an icon, left to right and top to bottom, as a picture of every
     * entry of a kind: each draws itself in the area it is given.
     */
    static Icon quartered(List<BiConsumer<Canvas, Rect>> parts) {
        return (canvas, x, y) -> drawQuartered(parts, canvas, x, y);
    }

    private static void drawQuartered(List<BiConsumer<Canvas, Rect>> parts, Canvas canvas, int x, int y) {
        int half = SIZE / 2;
        for (int index = 0; index < parts.size(); index++) {
            parts.get(index).accept(canvas, new Rect(x + index % 2 * half, y + index / 2 * half, half, half));
        }
    }

    /** This picture with a badge over it, one of Flatgen's own drawn where an item's count goes, such as a plus. */
    static Icon badged(Icon icon, String badge) {
        Icon over = own(badge);
        return (canvas, x, y) -> drawOver(icon, over, canvas, x, y);
    }

    private static void drawOver(Icon below, Icon above, Canvas canvas, int x, int y) {
        below.draw(canvas, x, y);
        above.draw(canvas, x, y);
    }

    /** A texture 16 by 16 pixels, by its location, such as {@code skyliners:textures/gui/airport.png}. */
    static Icon texture(String location) {
        return (canvas, x, y) -> canvas.texture(location, x, y);
    }

    /** A picture a rule or a file names: an item's or a 16 by 16 texture's. */
    static Icon of(Picture picture) {
        return picture.texture() ? texture(picture.id()) : item(picture.id());
    }
}
