package dev.flatgen.client.gui;

import dev.flatgen.client.gui.rules.PageFrame;
import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.mc.Screens;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A raised panel over the screen it came from, as a menu or a dialog is, placed as its kind places it, its content
 * scrolling where it is taller than the panel. A click outside the panel and Escape close it; the screen it came from
 * shows dimmed behind it.
 */
public abstract class PanelScreen extends FlatgenScreen {
    /** The room the content leaves at its right for the bar of a panel that scrolls, in GUI pixels. */
    private static final int SCROLL_BAR_ROOM = 4;
    /** The most of the screen's height a panel in its middle takes. */
    private static final float MOST_HEIGHT = 0.95F;

    private final Screen parent;
    /** The panel as last laid out, outside which a click closes it. */
    private Rect panel = new Rect(0, 0, 0, 0);
    /** How far a panel too tall for the screen is scrolled, kept as it is laid out again. */
    private final ScrollGroup.Position scroll = new ScrollGroup.Position();

    /** A panel titled so, the narrator's name for it, over {@code parent}. */
    protected PanelScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    /** How wide the panel is, the space inside its edges included, in GUI pixels. */
    protected abstract int panelWidth();

    /** The space inside the panel's edges, in GUI pixels. */
    protected abstract int padding();

    /** The panel's sprite. */
    protected abstract String surface();

    /** How tall the content is, this wide, in GUI pixels. */
    protected abstract int contentHeight(int width);

    /** The content laid out from this corner down, this wide: its widgets, and the Y just below them. */
    protected abstract ScrollGroup.Laid content(int left, int top, int width);

    /** Where the panel goes on a screen this big, this wide and as tall as {@code wanted} where there is room. */
    protected abstract Rect place(int width, int height, int panelWidth, int wanted);

    @Override
    protected final List<Widget> layOut(int width, int height) {
        int panelWidth = Math.min(panelWidth(), width - 2 * PageFrame.MARGIN);
        int inside = padding();
        int wanted = contentHeight(panelWidth - 2 * inside) + 2 * inside;
        Rect placed = place(width, height, panelWidth, wanted);
        panel = placed;
        List<Widget> widgets = new ArrayList<>(List.of(new Surface(surface(), placed)));
        if (wanted <= placed.height()) {
            widgets.addAll(content(placed.x() + inside, placed.y() + inside, panelWidth - 2 * inside).widgets());
        } else {
            int windowInset = inside - ScrollGroup.INSET;
            int contentWidth = panelWidth - 2 * inside - SCROLL_BAR_ROOM;
            widgets.add(new ScrollGroup(new Rect(placed.x() + inside, placed.y() + windowInset, contentWidth,
                    placed.height() - 2 * windowInset), top -> content(placed.x() + inside, top, contentWidth),
                    scroll));
        }
        return widgets;
    }

    /** Whether a click outside the panel closes it; a question, which only its answers close, says not. */
    protected boolean closesOnClickOutside() {
        return true;
    }

    /** A panel in the middle of a screen this big, as tall as {@code wanted} up to nearly the screen's height. */
    protected static Rect centered(int width, int height, int panelWidth, int wanted) {
        int panelHeight = Math.min(wanted, Math.round(height * MOST_HEIGHT));
        return new Rect((width - panelWidth) / 2, (height - panelHeight) / 2, panelWidth, panelHeight);
    }

    /** A click outside the panel closes it, where the panel lets it. */
    @Override
    protected boolean click(double x, double y, int button) {
        if (!panel.contains(x, y)) {
            if (closesOnClickOutside()) {
                onClose();
            }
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
