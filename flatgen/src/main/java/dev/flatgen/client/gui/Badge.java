package dev.flatgen.client.gui;

import static dev.flatgen.client.gui.Look.WARNING_SIGN;
import static dev.flatgen.client.gui.Look.WARNING_TILE;

import dev.flatgen.client.gui.rules.Rect;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

/**
 * A fact as a picture: an icon on a dark tile (struck through, {@link Icon#struck}, for a "no"), or a warning's sign on
 * an amber one, with a tooltip saying it in words. What it shows may change from frame to frame; when there is nothing
 * to show it draws nothing.
 */
public final class Badge implements Control {
    /** The border around a badge's icon, in GUI pixels. */
    private static final int BORDER = 2;
    /** A badge's size, in GUI pixels: an icon and its border. */
    public static final int SIZE = Icon.SIZE + 2 * BORDER;
    private static final int TILE = 0x60000000;
    /** The inset of a warning's sign in its icon's square, larger than a line icon's so its mark stays clear. */
    private static final int SIGN_INSET = 2;

    private final Rect bounds;
    private final Supplier<Optional<Look>> look;
    /** The sprite behind its icon, where it isn't the dark tile. */
    private final Optional<String> tile;

    /**
     * What a badge shows.
     *
     * @param icon    its picture
     * @param tooltip what it says in words
     */
    public record Look(Icon icon, List<Component> tooltip) {
    }

    public Badge(Rect bounds, Supplier<Optional<Look>> look) {
        this(bounds, look, Optional.empty());
    }

    private Badge(Rect bounds, Supplier<Optional<Look>> look, Optional<String> tile) {
        this.bounds = bounds;
        this.look = look;
        this.tile = tile;
    }

    /** A warning: its sign on an amber tile, saying these words; nothing while there are none. */
    public static Badge warning(Rect bounds, Supplier<List<Component>> words) {
        return new Badge(bounds, () -> Optional.of(words.get()).filter(lines -> !lines.isEmpty())
                .map(lines -> new Look(Badge::drawSign, lines)),
                Optional.of(WARNING_TILE));
    }

    private static void drawSign(Canvas canvas, int x, int y) {
        canvas.sprite(WARNING_SIGN, new Rect(x + SIGN_INSET, y + SIGN_INSET, Icon.SIZE - 2 * SIGN_INSET,
                Icon.SIZE - 2 * SIGN_INSET));
    }

    @Override
    public void draw(Canvas canvas, int mouseX, int mouseY) {
        Optional<Look> now = look.get();
        if (now.isEmpty()) {
            return;
        }
        tile.ifPresentOrElse(sprite -> canvas.sprite(sprite, bounds), () -> canvas.fill(bounds, TILE));
        now.get().icon().draw(canvas, bounds.x() + (bounds.width() - Icon.SIZE) / 2,
                bounds.y() + (bounds.height() - Icon.SIZE) / 2);
        if (bounds.contains(mouseX, mouseY)) {
            canvas.tooltipBelow(now.get().tooltip(), bounds);
        }
    }

    @Override
    public List<Component> tooltip() {
        return look.get().map(Look::tooltip).orElse(List.of());
    }

    /** Its words, as its tooltip shows them. */
    @Override
    public Optional<Narration> narration() {
        return look.get().map(now -> Narration.said(now.tooltip()));
    }

    /** A badge takes the focus only while it shows a fact, so the ring never goes round nothing. */
    @Override
    public List<Widget> focusables() {
        return look.get().isPresent() ? List.of(this) : List.of();
    }

    @Override
    public Rect bounds() {
        return bounds;
    }
}
