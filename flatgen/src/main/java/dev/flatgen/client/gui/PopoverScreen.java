package dev.flatgen.client.gui;

import dev.flatgen.client.gui.rules.Rect;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A popover over the screen it came from, opened from a control there: a raised panel holding what its owner lays out
 * in it, anchored as every such panel is ({@link AnchoredScreen}).
 */
public final class PopoverScreen extends AnchoredScreen {
    /** The space inside the panel's edges, in GUI pixels. */
    private static final int PADDING = 8;

    private final int width;
    private final Content content;

    /** What a popover holds. */
    public interface Content {
        /** How tall it is, this wide, in GUI pixels. */
        int height(int width);

        /** Its widgets in this place, with what closes the popover. */
        List<Widget> at(Rect place, Runnable close);
    }

    /**
     * A popover titled so, the narrator's name for it, from the control at {@code anchor} on {@code parent}, lining up
     * with this edge of it.
     *
     * @param width the panel's width, in GUI pixels, the space inside its edges included
     */
    public PopoverScreen(Component title, Screen parent, Supplier<Rect> anchor, Edge edge, int width,
            Content content) {
        super(title, parent, anchor, edge);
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
    protected int contentHeight(int contentWidth) {
        return content.height(contentWidth);
    }

    @Override
    protected ScrollGroup.Laid content(int left, int top, int contentWidth) {
        int height = content.height(contentWidth);
        return new ScrollGroup.Laid(content.at(new Rect(left, top, contentWidth, height), this::onClose),
                top + height);
    }
}
