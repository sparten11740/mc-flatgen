package dev.flatgen.client.gui.rules;

import java.util.OptionalInt;

/**
 * Where a button's parts go, the same for every button: its picture in a square slot a fixed inset from its left edge,
 * its words a fixed gap after the slot, and what it carries at its right, such as a switch's track, the same inset from
 * its right edge, the words between them from the left. A button too narrow for its words shows its picture alone, in
 * the middle, and what it carries at its right still at its right.
 */
public final class ButtonLayout {
    /** The side of the square slot a button's picture is drawn in, in GUI pixels. */
    public static final int SLOT = 16;
    /** Space between a button's edges and its picture or what it carries at its right, in GUI pixels. */
    public static final int INSET = 6;
    /** Space between the picture and the words, and between the words and what follows them, in GUI pixels. */
    public static final int GAP = 4;

    private ButtonLayout() {
    }

    /**
     * Where a button's parts go across it.
     *
     * @param pictureX   where the picture's slot starts
     * @param wordsX     where the words start
     * @param wordsWidth how wide the words may be; 0 when the button shows its picture alone
     * @param trailingX  where what the button carries at its right starts; none when it carries nothing
     */
    public record Parts(int pictureX, int wordsX, int wordsWidth, OptionalInt trailingX) {
        /** Whether the button shows its picture without its words, too narrow for them. */
        public boolean pictureOnly() {
            return wordsWidth == 0;
        }
    }

    /** How wide a button is that shows its picture, words this wide and this much at its right (0: nothing). */
    public static int width(int wordsWidth, int trailingWidth) {
        return INSET + SLOT + GAP + wordsWidth + (trailingWidth > 0 ? GAP + trailingWidth : 0) + INSET;
    }

    /** How wide a button is that shows its picture alone. */
    public static int pictureOnlyWidth() {
        return INSET + SLOT + INSET;
    }

    /** Lays a button's parts out across it: its words this wide, this much at its right (0: nothing). */
    public static Parts layOut(Rect bounds, int wordsWidth, int trailingWidth) {
        OptionalInt trailing = trailingWidth > 0 ? OptionalInt.of(bounds.right() - INSET - trailingWidth)
                : OptionalInt.empty();
        if (bounds.width() < width(wordsWidth, trailingWidth)) {
            int pictureX = trailing.isPresent() ? bounds.x() + INSET : bounds.x() + (bounds.width() - SLOT) / 2;
            return new Parts(pictureX, pictureX + SLOT, 0, trailing);
        }
        int pictureX = bounds.x() + INSET;
        int wordsX = pictureX + SLOT + GAP;
        int wordsEnd = trailing.isPresent() ? trailing.getAsInt() - GAP : bounds.right() - INSET;
        return new Parts(pictureX, wordsX, wordsEnd - wordsX, trailing);
    }
}
