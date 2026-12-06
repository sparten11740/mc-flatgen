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
    /** The most of the screen's height the sheet takes. */
    private static final float MOST_HEIGHT = 0.95F;

    private final int width;
    private final Content content;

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
        return new ScrollGroup.Laid(content.at(new Rect(left, top, contentWidth, height), this::onClose),
                top + height);
    }

    /** In the middle of the screen, as tall as its content up to {@link #MOST_HEIGHT} of the screen. */
    @Override
    protected Rect place(int screenWidth, int screenHeight, int panelWidth, int wanted) {
        int panelHeight = Math.min(wanted, Math.round(screenHeight * MOST_HEIGHT));
        return new Rect((screenWidth - panelWidth) / 2, (screenHeight - panelHeight) / 2, panelWidth, panelHeight);
    }
}
