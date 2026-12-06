package dev.flatgen.client.gui;

import dev.flatgen.client.gui.rules.PageFrame;
import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.mc.Screens;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A raised panel over the screen it came from, opened from a control there, as a menu or a popover is: under the
 * control, its left or right edge at the control's, above the control where there is more room there, kept on the
 * screen, its content scrolling where it is taller than the room it has. A click outside the panel and Escape close it;
 * the screen it came from shows dimmed behind it.
 */
public abstract class AnchoredScreen extends FlatgenScreen {
    /** The space between the control and the panel, in GUI pixels. */
    private static final int AWAY = 2;
    /** The room the content leaves at its right for the bar of a panel that scrolls, in GUI pixels. */
    private static final int SCROLL_BAR_ROOM = 4;

    private final Screen parent;
    /** Where the control that opened the panel is now, as the screen behind lays it out again. */
    private final Supplier<Rect> anchor;
    private final Edge edge;
    /** The panel as last laid out, outside which a click closes it. */
    private Rect panel = new Rect(0, 0, 0, 0);

    /** Which of the control's edges the panel's lines up with. */
    public enum Edge {
        LEFT, RIGHT
    }

    /** A panel titled so, the narrator's name for it, from the control at {@code anchor} on {@code parent}. */
    protected AnchoredScreen(Component title, Screen parent, Supplier<Rect> anchor, Edge edge) {
        super(title);
        this.parent = parent;
        this.anchor = anchor;
        this.edge = edge;
    }

    /** How wide the panel is, the space inside its edges included, in GUI pixels. */
    protected abstract int panelWidth();

    /** The space inside the panel's edges, in GUI pixels. */
    protected abstract int padding();

    /** How tall the content is, this wide, in GUI pixels. */
    protected abstract int contentHeight(int width);

    /** The content laid out from this corner down, this wide: its widgets, and the Y just below them. */
    protected abstract ScrollGroup.Laid content(int left, int top, int width);

    @Override
    protected final List<Widget> layOut(int width, int height) {
        Rect control = anchor.get();
        int panelWidth = panelWidth();
        int inside = padding();
        int wanted = contentHeight(panelWidth - 2 * inside) + 2 * inside;
        int x = Math.max(PageFrame.MARGIN, Math.min(edge == Edge.LEFT ? control.x() : control.right() - panelWidth,
                width - PageFrame.MARGIN - panelWidth));
        int roomBelow = height - PageFrame.MARGIN - control.bottom() - AWAY;
        int roomAbove = control.y() - AWAY - PageFrame.MARGIN;
        boolean below = wanted <= roomBelow || roomBelow >= roomAbove;
        int panelHeight = Math.min(wanted, below ? roomBelow : roomAbove);
        panel = new Rect(x, below ? control.bottom() + AWAY : control.y() - AWAY - panelHeight, panelWidth,
                panelHeight);
        List<Widget> widgets = new ArrayList<>(List.of(new Surface(Look.TOOLTIP, panel)));
        if (wanted <= panelHeight) {
            widgets.addAll(content(x + inside, panel.y() + inside, panelWidth - 2 * inside).widgets());
        } else {
            int windowInset = inside - ScrollGroup.INSET;
            int contentWidth = panelWidth - 2 * inside - SCROLL_BAR_ROOM;
            widgets.add(new ScrollGroup(new Rect(x + inside, panel.y() + windowInset, contentWidth,
                    panelHeight - 2 * windowInset), top -> content(x + inside, top, contentWidth)));
        }
        return widgets;
    }

    /** A click outside the panel closes it. */
    @Override
    protected boolean click(double x, double y, int button) {
        if (!panel.contains(x, y)) {
            onClose();
            return true;
        }
        return super.click(x, y, button);
    }

    /** Nothing: the panel has no title on the screen. */
    @Override
    protected void drawBehind(Canvas canvas) {
    }

    /** The screen the panel came from, dimmed behind it. */
    @Override
    protected Optional<Screen> behind() {
        return Optional.of(parent);
    }

    @Override
    public void onClose() {
        Screens.show(parent);
    }
}
