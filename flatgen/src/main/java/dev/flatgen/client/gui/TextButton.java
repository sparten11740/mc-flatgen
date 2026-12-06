package dev.flatgen.client.gui;

import dev.flatgen.client.gui.rules.ButtonLayout;
import dev.flatgen.client.gui.rules.Modifiers;
import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.client.gui.rules.WidgetDescription;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

/**
 * A button with a label that does something when clicked, sounding as the game's own buttons do, with a picture
 * before the label that says the same to a player who cannot read, laid out as every button is ({@link ButtonLayout});
 * placed too narrow for its label, it shows the picture alone. It can be unusable for a while, drawn so, with a
 * tooltip saying why.
 */
public final class TextButton implements Control {
    private final Icon icon;
    private final Supplier<Component> label;
    private final Rect bounds;
    private final Runnable action;
    private final BooleanSupplier active;
    private final Supplier<List<Component>> tooltip;
    /** What the button does, which its colour says. */
    private Look.ButtonKind kind = Look.ButtonKind.PLAIN;

    /** A button with a picture before its label, which may change, usable while {@code active} says so. */
    public TextButton(Icon icon, Supplier<Component> label, Rect bounds, Runnable action, BooleanSupplier active,
            Supplier<List<Component>> tooltip) {
        this.icon = icon;
        this.label = label;
        this.bounds = bounds;
        this.action = action;
        this.active = active;
        this.tooltip = tooltip;
    }

    /** A button with a picture before its label, always usable, without a tooltip. */
    public TextButton(Icon icon, Component label, Rect bounds, Runnable action) {
        this(icon, () -> label, bounds, action, () -> true, List::of);
    }

    /** How wide a button with a picture is whose label is this wide, in GUI pixels. */
    public static int width(int labelWidth) {
        return ButtonLayout.width(labelWidth, 0);
    }

    /** How wide a button with this picture, perhaps wider than an icon, is whose label is this wide, in GUI pixels. */
    public static int width(Icon picture, int labelWidth) {
        return width(labelWidth) + picture.width() - Icon.SIZE;
    }

    /** The button drawn as one of the look's kinds, such as the green one that goes ahead. */
    public TextButton kind(Look.ButtonKind buttonKind) {
        this.kind = buttonKind;
        return this;
    }

    /** Draws the picture with its top left corner here, dimmed while unusable. */
    private void drawPicture(Canvas canvas, int x, int y, boolean usable) {
        Rect picture = new Rect(x, y, icon.width(), Icon.SIZE);
        icon.draw(canvas, picture.x(), picture.y());
        dimUnless(usable, canvas, picture);
    }

    @Override
    public void draw(Canvas canvas, int mouseX, int mouseY) {
        boolean usable = active.getAsBoolean();
        boolean hovered = bounds.contains(mouseX, mouseY);
        canvas.sprite(Look.button(kind, hovered, usable), bounds);
        Component words = label.get();
        int wider = icon.width() - Icon.SIZE;
        ButtonLayout.Parts parts = ButtonLayout.layOut(bounds, canvas.textWidth(words) + wider, 0);
        if (parts.pictureOnly()) {
            drawPicture(canvas, bounds.x() + (bounds.width() - icon.width()) / 2,
                    bounds.y() + (bounds.height() - Icon.SIZE) / 2, usable);
        } else {
            drawPicture(canvas, parts.pictureX(), TextStyle.BODY.pictureTop(bounds.y(), bounds.height()), usable);
            canvas.text(words, parts.wordsX() + wider, TextStyle.BODY.top(bounds.y(), bounds.height()),
                    usable ? kind.label() : Look.DISABLED);
        }
        List<Component> lines = tooltip.get();
        if (hovered && !lines.isEmpty()) {
            canvas.tooltipBelow(lines, bounds);
        }
    }

    private static void dimUnless(boolean usable, Canvas canvas, Rect picture) {
        if (!usable) {
            canvas.dim(picture);
        }
    }

    @Override
    public boolean click(double x, double y, int button, Modifiers modifiers) {
        return Control.clicked(bounds, x, y, button, active, action);
    }

    /** Enter or Space uses it while it has the focus, as a click does. */
    @Override
    public boolean key(int keyCode, Modifiers modifiers) {
        return Control.keyed(keyCode, active, action);
    }

    @Override
    public List<Component> tooltip() {
        return tooltip.get();
    }

    @Override
    public Optional<Narration> narration() {
        Component name = label.get();
        return Optional.of(name.getString().isEmpty() ? Narration.button(tooltip.get(), active.getAsBoolean())
                : Narration.button(name, active.getAsBoolean(), tooltip.get()));
    }

    @Override
    public Rect bounds() {
        return bounds;
    }

    @Override
    public List<WidgetDescription> describe() {
        String text = label.get().getString().isEmpty() && !tooltip.get().isEmpty()
                ? tooltip.get().get(0).getString() : label.get().getString();
        return List.of(new WidgetDescription("button", text, bounds, active.getAsBoolean(), ""));
    }
}
