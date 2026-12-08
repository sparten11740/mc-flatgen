package dev.flatgen.client.gui;

import dev.flatgen.client.gui.rules.Rect;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A dialog over the screen it came from: a sheet in the middle of the screen holding what its owner lays out in it, as
 * tall as that up to nearly the screen's height, scrolling beyond.
 */
public final class DialogScreen extends PanelScreen {
    /** The space inside the sheet's edges, in GUI pixels. */
    private static final int PADDING = 8;

    private final int width;
    private final Content content;
    /** The content's width and height as last laid out, in GUI pixels. */
    private int laidWidth;
    private int laidHeight;

    /** What a dialog holds. */
    public interface Content {
        /** How tall it is, this wide, in GUI pixels. */
        int height(int width);

        /** Its widgets in this place, with what closes the dialog. */
        List<Widget> at(Rect place, Runnable close);
    }

    /**
     * A dialog titled so, the narrator's name for it, over {@code parent}.
     *
     * @param width the sheet's width, in GUI pixels, the space inside its edges included
     */
    public DialogScreen(Component title, Screen parent, int width, Content content) {
        super(title, parent);
        this.width = width;
        this.content = content;
    }

    @Override
    protected int panelWidth() {
        return width;
    }

    @Override
    protected int padding() {
        return PADDING;
    }

    @Override
    protected String surface() {
        return Look.SHEET;
    }

    @Override
    protected int contentHeight(int contentWidth) {
        return content.height(contentWidth);
    }

    @Override
    protected ScrollGroup.Laid content(int left, int top, int contentWidth) {
        int height = content.height(contentWidth);
        laidWidth = contentWidth;
        laidHeight = height;
        return new ScrollGroup.Laid(content.at(new Rect(left, top, contentWidth, height), this::onClose),
                top + height);
    }

    /** Lays the dialog out again once its content grows or shrinks, as when one of its rows gains a line. */
    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY) {
        if (content.height(laidWidth) != laidHeight) {
            rebuildWidgets();
        }
        super.draw(canvas, mouseX, mouseY);
    }

    @Override
    protected Rect place(int screenWidth, int screenHeight, int panelWidth, int wanted) {
        return centered(screenWidth, screenHeight, panelWidth, wanted);
    }
}
