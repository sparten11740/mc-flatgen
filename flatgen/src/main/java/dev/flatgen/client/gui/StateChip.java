package dev.flatgen.client.gui;

import dev.flatgen.client.gui.rules.Modifiers;
import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.client.gui.rules.WidgetDescription;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.network.chat.Component;

/**
 * A control that says how a thing stands, in small pictures and words, and opens what changes it (F34): grey while the
 * thing stands as it comes, blue once changed, as tall as the controls beside it, with a caret saying it opens more.
 */
public final class StateChip implements Control {
    /** The space inside its ends, a small picture's side and the space after one, in GUI pixels. */
    private static final int PADDING = 6;
    private static final int PICTURE = Icon.SIZE - 2 * Icon.LINE_INSET;
    private static final int GAP = 2;
    private static final Component BETWEEN = Component.literal(" · ");

    private final Rect bounds;
    private final Supplier<List<Part>> parts;
    private final BooleanSupplier changed;
    private final Runnable open;
    private final Supplier<List<Component>> tooltip;

    /**
     * One thing the chip says: a small picture, if it has one, and words.
     *
     * @param icon   the name of the line icon before the words, if any
     * @param words  the words; none for a picture that says it alone
     * @param spoken what the narrator says for it, as words where the chip shows letters
     */
    public record Part(Optional<String> icon, Component words, Component spoken) {
    }

    /**
     * A chip saying these parts in this place.
     *
     * @param changed whether the thing stands otherwise than it comes, which turns the chip blue
     * @param open    what clicking the chip does
     * @param tooltip the chip's tooltip, its first line its name
     */
    public StateChip(Rect bounds, Supplier<List<Part>> parts, BooleanSupplier changed, Runnable open,
            Supplier<List<Component>> tooltip) {
        this.bounds = bounds;
        this.parts = parts;
        this.changed = changed;
        this.open = open;
        this.tooltip = tooltip;
    }

    /** How wide a chip saying these parts is, its words as wide as {@code textWidth} measures them. */
    public static int width(List<Part> parts, ToIntFunction<Component> textWidth) {
        int width = 2 * PADDING + GAP + PICTURE;
        for (int index = 0; index < parts.size(); index++) {
            Part part = parts.get(index);
            width += textWidth.applyAsInt(part.words()) + (part.icon().isPresent() ? PICTURE + gapAfter(part) : 0)
                    + (index > 0 ? textWidth.applyAsInt(BETWEEN) : 0);
        }
        return width;
    }

    @Override
    public void draw(Canvas canvas, int mouseX, int mouseY) {
        boolean blue = changed.getAsBoolean();
        boolean hovered = bounds.contains(mouseX, mouseY);
        if (blue) {
            canvas.sprite(Look.TAB_CHOSEN, bounds);
        } else {
            canvas.button(bounds, hovered, true);
        }
        int color = blue ? Look.ON_ACCENT : Look.TEXT;
        int x = bounds.x() + PADDING;
        int pictureY = bounds.y() + (bounds.height() - PICTURE) / 2;
        int textY = TextStyle.BODY.top(bounds.y(), bounds.height());
        List<Part> said = parts.get();
        int end = bounds.right() - PADDING - GAP - PICTURE;
        for (int index = 0; index < said.size() && x < end; index++) {
            x = drawPart(canvas, said.get(index), index > 0, x, end, pictureY, textY, color);
        }
        canvas.sprite(Look.icon("chevron_down"), new Rect(end + GAP, pictureY, PICTURE, PICTURE));
        if (hovered && !tooltip.get().isEmpty()) {
            canvas.tooltipBelow(tooltip.get(), bounds);
        }
    }

    /**
     * Draws a part from here, after a dot where it follows another and the dot fits, its words cut with an ellipsis
     * where they would run past the end; returns where the next goes, the end once there is no room for one.
     */
    private static int drawPart(Canvas canvas, Part part, boolean follows, int x, int end, int pictureY, int textY,
            int color) {
        int at = x;
        if (follows) {
            int dot = canvas.textWidth(BETWEEN, TextStyle.BODY);
            if (at + dot >= end) {
                return end;
            }
            canvas.text(BETWEEN, at, textY, color);
            at += dot;
        }
        if (part.icon().isPresent() && at + PICTURE <= end) {
            canvas.sprite(Look.icon(part.icon().get()), new Rect(at, pictureY, PICTURE, PICTURE));
            at += PICTURE + gapAfter(part);
        }
        Component shown = canvas.fitted(part.words(), Math.max(0, end - at), TextStyle.BODY);
        canvas.text(shown, at, textY, color);
        return shown.getString().equals(part.words().getString()) ? at + canvas.textWidth(shown, TextStyle.BODY) : end;
    }

    /** The space after a part's picture: none for a picture that stands alone, without words. */
    private static int gapAfter(Part part) {
        return part.words().getString().isEmpty() ? 0 : GAP;
    }

    /** The words the chip says, one string. */
    private String said() {
        return String.join(", ", parts.get().stream().map(part -> part.spoken().getString()).toList());
    }

    @Override
    public boolean click(double x, double y, int button, Modifiers modifiers) {
        return Control.clicked(bounds, x, y, button, () -> true, open);
    }

    /** Enter or Space opens what the chip opens while it has the focus, as a click does. */
    @Override
    public boolean key(int keyCode, Modifiers modifiers) {
        return Control.keyed(keyCode, () -> true, open);
    }

    @Override
    public List<Component> tooltip() {
        return tooltip.get();
    }

    @Override
    public Optional<Narration> narration() {
        List<Component> lines = tooltip.get();
        Component title = lines.isEmpty() ? Component.literal(said()) : lines.get(0);
        return Optional.of(Narration.button(Component.empty().append(title).append(": " + said()), true,
                lines.isEmpty() ? List.of() : lines.subList(1, lines.size())));
    }

    @Override
    public Rect bounds() {
        return bounds;
    }

    @Override
    public List<WidgetDescription> describe() {
        return List.of(new WidgetDescription("chip", Narration.name(tooltip.get()).getString(), bounds, true,
                said()));
    }
}
