package dev.flatgen.client.gui;

import dev.flatgen.client.gui.rules.Modifiers;
import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.client.gui.rules.WidgetDescription;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

/**
 * One of a row of choices, a picture with a word under it, or the word alone: the chosen one stands on the blue fill
 * ({@link Look#TAB_CHOSEN}) with its word light blue and in bold, so which is chosen shows by fill and weight, not by
 * colour alone; one under the mouse shows the grey button. A click chooses it; its tooltip says its row and its word.
 */
public final class PictureChoice implements Control {
    /** A choice with a picture: its width and height, and its picture's side, in GUI pixels. */
    public static final int WIDTH = 44;
    public static final int HEIGHT = 40;
    private static final int PICTURE = 24;
    /** A choice of words alone: its height, and the space at each side of its word, in GUI pixels. */
    public static final int WORD_HEIGHT = 16;
    private static final int WORD_PADDING = 5;
    private static final int TOP = 3;

    private final Optional<BiConsumer<Canvas, Rect>> picture;
    private final Component word;
    private final Rect bounds;
    private final BooleanSupplier chosen;
    private final Runnable choose;
    private final Supplier<List<Component>> tooltip;

    private PictureChoice(Optional<BiConsumer<Canvas, Rect>> picture, Component word, Rect bounds,
            BooleanSupplier chosen, Runnable choose, Supplier<List<Component>> tooltip) {
        this.picture = picture;
        this.word = word;
        this.bounds = bounds;
        this.chosen = chosen;
        this.choose = choose;
        this.tooltip = tooltip;
    }

    /** A choice showing a picture, drawn into the square it is given, with the word under it. */
    public static PictureChoice of(BiConsumer<Canvas, Rect> picture, Component word, Rect bounds,
            BooleanSupplier chosen, Runnable choose, Supplier<List<Component>> tooltip) {
        return new PictureChoice(Optional.of(picture), word, bounds, chosen, choose, tooltip);
    }

    /** A choice showing its word alone. */
    public static PictureChoice word(Component word, Rect bounds, BooleanSupplier chosen, Runnable choose,
            Supplier<List<Component>> tooltip) {
        return new PictureChoice(Optional.empty(), word, bounds, chosen, choose, tooltip);
    }

    /** How wide a choice of words alone is whose word is this wide, in GUI pixels. */
    public static int wordWidth(int textWidth) {
        return textWidth + 2 * WORD_PADDING;
    }

    @Override
    public void draw(Canvas canvas, int mouseX, int mouseY) {
        boolean isChosen = chosen.getAsBoolean();
        boolean hovered = bounds.contains(mouseX, mouseY);
        if (isChosen) {
            canvas.sprite(Look.TAB_CHOSEN, bounds);
        } else {
            canvas.button(bounds, hovered, true);
        }
        TextStyle style = isChosen ? TextStyle.STRONG : TextStyle.BODY;
        int color = isChosen ? Look.ON_ACCENT : Look.TEXT;
        if (picture.isPresent()) {
            picture.get().accept(canvas, new Rect(bounds.x() + (bounds.width() - PICTURE) / 2, bounds.y() + TOP,
                    PICTURE, PICTURE));
            Rect line = new Rect(bounds.x(), bounds.y() + TOP + PICTURE, bounds.width(),
                    bounds.height() - TOP - PICTURE);
            canvas.centeredText(canvas.fitted(word, bounds.width() - 2, style), line, color, style);
        } else {
            canvas.centeredText(word, bounds, color, style);
        }
        if (hovered && !tooltip.get().isEmpty()) {
            canvas.tooltipBelow(tooltip.get(), bounds);
        }
    }

    @Override
    public boolean click(double x, double y, int button, Modifiers modifiers) {
        return Control.clicked(bounds, x, y, button, () -> true, choose);
    }

    /** Enter or Space chooses it while it has the focus, as a click does. */
    @Override
    public boolean key(int keyCode, Modifiers modifiers) {
        return Control.keyed(keyCode, () -> true, choose);
    }

    @Override
    public List<Component> tooltip() {
        return tooltip.get();
    }

    @Override
    public Optional<Narration> narration() {
        return Optional.of(Narration.toggle(word, chosen.getAsBoolean(), true, tooltip.get()));
    }

    @Override
    public Rect bounds() {
        return bounds;
    }

    @Override
    public List<WidgetDescription> describe() {
        return List.of(new WidgetDescription("choice", word.getString(), bounds, true,
                chosen.getAsBoolean() ? "chosen" : ""));
    }
}
