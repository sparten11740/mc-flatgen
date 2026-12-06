package dev.flatgen.client.gui;

import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.client.gui.rules.WidgetDescription;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;

/**
 * A short notice on a dark pill, its own picture and a few words, cut with an ellipsis where they would run past it,
 * that says more in its tooltip: it takes the focus, so the keyboard and the narrator reach what it says.
 */
public final class Notice implements Control {
    /** Space after the words, in GUI pixels. */
    private static final int PADDING = 5;

    private final Icon icon;
    private final Component words;
    private final List<Component> tooltip;
    private final Rect bounds;

    /** A notice of this picture and these words, its tooltip saying more, in this place. */
    public Notice(Icon icon, Component words, List<Component> tooltip, Rect bounds) {
        this.icon = icon;
        this.words = words;
        this.tooltip = List.copyOf(tooltip);
        this.bounds = bounds;
    }

    /** How wide a notice is whose words are this wide, in GUI pixels. */
    public static int width(int wordsWidth) {
        return Icon.SIZE + wordsWidth + PADDING;
    }

    @Override
    public void draw(Canvas canvas, int mouseX, int mouseY) {
        Component shown = canvas.fitted(words, bounds.width() - Icon.SIZE - PADDING, TextStyle.BODY);
        canvas.sprite(Look.CHIP, bounds);
        icon.draw(canvas, bounds.x(), TextStyle.BODY.pictureTop(bounds.y(), bounds.height()));
        canvas.text(shown, bounds.x() + Icon.SIZE, TextStyle.BODY.top(bounds.y(), bounds.height()), Look.TEXT);
        if (bounds.contains(mouseX, mouseY)) {
            canvas.tooltipBelow(tooltip, bounds);
        }
    }

    @Override
    public List<Component> tooltip() {
        return tooltip;
    }

    /** Its words, as its tooltip says them. */
    @Override
    public Optional<Narration> narration() {
        return Optional.of(Narration.said(tooltip));
    }

    @Override
    public Rect bounds() {
        return bounds;
    }

    @Override
    public List<WidgetDescription> describe() {
        return List.of(new WidgetDescription("notice", words.getString(), bounds, true,
                String.join(" ", tooltip.stream().map(Component::getString).toList())));
    }
}
