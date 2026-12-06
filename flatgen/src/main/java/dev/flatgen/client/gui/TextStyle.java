package dev.flatgen.client.gui;

/**
 * The kinds of text Flatgen's screens draw, each in the Inter font Flatgen ships at a size of its own. Each is defined
 * once for every count of window pixels a GUI pixel can be up to {@link #SHARPEST}, as {@code
 * flatgen:<name>_<pixels>}, its glyphs drawn at that many pixels so text stays sharp at every {@link
 * dev.flatgen.client.gui.rules.LayoutScale}; {@code tools/modern_look.py} writes the definitions.
 */
public enum TextStyle {
    /** Most text: labels, names, values. */
    BODY("body", 9, 7),
    /** Text that stands out within a line: a chosen tab, a card's name. */
    STRONG("strong", 9, 7),
    /** A screen's or a section's heading. */
    TITLE("title", 13, 10);

    /** The most window pixels per GUI pixel the fonts are defined for; beyond, the sharpest is drawn larger. */
    public static final int SHARPEST = 6;
    /** How far below the top a line is drawn from its baseline is, in GUI pixels, as the game places every glyph. */
    private static final float BASELINE = 7;
    /** How tall Inter's capitals are, as a share of its size. */
    private static final float CAP_HEIGHT = 0.727F;

    private final String name;
    private final int lineHeight;
    private final int size;
    /** How far below the top a line is drawn from the middle of its capitals is, in GUI pixels. */
    private final float capitalsMiddle;

    TextStyle(String name, int lineHeight, int size) {
        this.name = name;
        this.lineHeight = lineHeight;
        this.size = size;
        this.capitalsMiddle = BASELINE - CAP_HEIGHT * size / 2;
    }

    /** The font that draws this text at this many window pixels per GUI pixel. */
    public String font(int pixelsPerUnit) {
        return "flatgen:" + name + "_" + Math.min(Math.max(pixelsPerUnit, 1), SHARPEST);
    }

    /**
     * Where to draw a line of it so the middle of its capitals is level with the middle of a row this tall from this
     * top, to the nearest GUI pixel (F35).
     */
    public int top(int rowTop, int rowHeight) {
        return rowTop + Math.round(rowHeight / 2F - capitalsMiddle);
    }

    /**
     * Where to draw a picture beside a line of it in a row this tall from this top: in the middle of the row, as the
     * letters' capitals are, each to the nearest GUI pixel. A picture without words sits there too, so a row of buttons
     * lines up.
     */
    public int pictureTop(int rowTop, int rowHeight) {
        return rowTop + (rowHeight - Icon.SIZE) / 2;
    }

    /** The font's size, as {@code tools/modern_look.py} defines it, in GUI pixels. */
    int size() {
        return size;
    }

    /** The name of its font definitions, as {@code body}. */
    String fontName() {
        return name;
    }

    /** How tall a line of it is, in GUI pixels. */
    public int lineHeight() {
        return lineHeight;
    }
}
