package dev.flatgen.client.gui;

import dev.flatgen.client.gui.rules.PageFrame;
import dev.flatgen.client.gui.rules.Rect;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A menu over the screen it came from, opened from a button there: rows on a raised panel under the button, groups of
 * them parted by lines, scrolling when they are more than fit below the button. A row that does something closes the
 * menu first; one that stays, such as a switch, keeps it open to be turned over again. A click outside the panel and
 * Escape close it.
 */
public final class MenuScreen extends PanelScreen {
    /** The panel's width, a row's height and the space inside the panel's edges, in GUI pixels. */
    private static final int WIDTH = 160;
    private static final int ROW = 20;
    private static final int PADDING = 3;
    /** The height of the line parting two groups, with the space around it, in GUI pixels. */
    private static final int SEPARATOR = 7;
    /** The space between the button and the panel, in GUI pixels. */
    private static final int AWAY = 2;

    /** Where the button that opened the menu is now, as the screen behind lays it out again. */
    private final Supplier<Rect> button;
    private final List<List<Row>> groups;

    /** A row of a menu, made for its place in the panel, with what closes the menu. */
    @FunctionalInterface
    public interface Row {
        /** The row's widget in this place. */
        Widget at(Rect place, Runnable close);
    }

    /**
     * A menu titled so, the narrator's name for it, under {@code button} on {@code parent}, of these groups of rows,
     * its right edge at the button's.
     *
     * @param button where the button that opened it is, in GUI pixels, as {@code parent} last laid it out
     */
    public MenuScreen(Component title, Screen parent, Supplier<Rect> button, List<List<Row>> groups) {
        super(title, parent);
        this.button = button;
        this.groups = List.copyOf(groups);
    }

    /**
     * A row with this picture and name that closes the menu and then does {@code action}.
     *
     * @param usable whether it can be used now
     * @param tip    what it does
     */
    public static Row action(Icon icon, Component label, Component tip, BooleanSupplier usable, Runnable action) {
        return (place, close) -> new MenuItem(icon, () -> label, place, () -> closeThen(close, action), usable,
                () -> List.of(label, tip));
    }

    /** A row that keeps the menu open, such as a switch: the widget made for its place. */
    public static Row staying(Function<Rect, Widget> widget) {
        return (place, close) -> widget.apply(place);
    }

    @Override
    protected int panelWidth() {
        return WIDTH;
    }

    @Override
    protected int padding() {
        return PADDING;
    }

    @Override
    protected String surface() {
        return Look.TOOLTIP;
    }

    /** Under the button, its right edge at the button's, kept on the screen; above it where there is more room. */
    @Override
    protected Rect place(int width, int height, int panelWidth, int wanted) {
        Rect control = button.get();
        int x = Math.max(PageFrame.MARGIN,
                Math.min(control.right() - panelWidth, width - PageFrame.MARGIN - panelWidth));
        int roomBelow = height - PageFrame.MARGIN - control.bottom() - AWAY;
        int roomAbove = control.y() - AWAY - PageFrame.MARGIN;
        boolean below = wanted <= roomBelow || roomBelow >= roomAbove;
        int panelHeight = Math.min(wanted, below ? roomBelow : roomAbove);
        return new Rect(x, below ? control.bottom() + AWAY : control.y() - AWAY - panelHeight, panelWidth,
                panelHeight);
    }

    @Override
    protected int contentHeight(int width) {
        return groups.stream().mapToInt(List::size).sum() * ROW + (groups.size() - 1) * SEPARATOR;
    }

    /** The groups' rows this wide from a corner down, lines parting the groups, and the height after them. */
    @Override
    protected ScrollGroup.Laid content(int left, int top, int width) {
        List<Widget> widgets = new ArrayList<>();
        int y = top;
        for (int index = 0; index < groups.size(); index++) {
            for (Row row : groups.get(index)) {
                widgets.add(row.at(new Rect(left, y, width, ROW), this::onClose));
                y += ROW;
            }
            if (index < groups.size() - 1) {
                Rect line = new Rect(left, y + SEPARATOR / 2, width, 1);
                widgets.add((canvas, mouseX, mouseY) -> canvas.fill(line, Look.DIVIDER));
                y += SEPARATOR;
            }
        }
        return new ScrollGroup.Laid(widgets, y);
    }

    private static void closeThen(Runnable close, Runnable action) {
        close.run();
        action.run();
    }
}
