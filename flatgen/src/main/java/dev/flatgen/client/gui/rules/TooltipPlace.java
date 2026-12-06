package dev.flatgen.client.gui.rules;

/** Where a tooltip's box goes, in GUI pixels: never over the control it tells about, never off the screen. */
public final class TooltipPlace {
    /** The space between a tooltip and the screen's edges, and between a control and its tooltip, in GUI pixels. */
    public static final int GAP = 4;

    private TooltipPlace() {
    }

    /**
     * A control's tooltip of this size: under the control, or above it where the screen has no room under it, as for a
     * button in the footer; kept inside the screen across.
     */
    public static Rect byControl(Rect control, int width, int height, int screenWidth, int screenHeight) {
        int below = control.bottom() + 2 * GAP;
        int above = control.y() - 2 * GAP - height;
        int top = below + height + GAP <= screenHeight || above < GAP ? below : above;
        return inScreen(new Rect(control.x() + GAP, top, width, height), screenWidth, screenHeight);
    }

    /** A tooltip's box moved in from the screen's edges where it would run past them. */
    public static Rect inScreen(Rect box, int screenWidth, int screenHeight) {
        int left = Math.max(GAP, Math.min(box.x(), screenWidth - box.width() - GAP));
        int top = Math.max(GAP, Math.min(box.y(), screenHeight - box.height() - GAP));
        return new Rect(left, top, box.width(), box.height());
    }
}
