package dev.flatgen.dimensions.client;

import dev.flatgen.client.gui.Icon;
import dev.flatgen.client.gui.SegmentedChoice;
import dev.flatgen.client.gui.TextStyle;
import dev.flatgen.client.gui.Widget;
import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.editor.client.panel.EditorContext;
import dev.flatgen.preset.rules.Dimension;
import java.util.Arrays;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * The dimensions as a segmented choice in the editor's header (F22), each its picture and its name, which choose the
 * stack the editor edits. A dimension with a stack of its own wears the flat badge, three stripes, on its picture.
 */
public final class DimensionTabs {
    /** The tabs' height with their track, in GUI pixels. */
    public static final int HEIGHT = SegmentedChoice.HEIGHT;

    private DimensionTabs() {
    }

    /** How wide the tabs are with their track, in GUI pixels, each wide enough for its name in bold, as when chosen. */
    public static int width(EditorContext editor) {
        return SegmentedChoice.width(options(editor));
    }

    /** The track and the tabs on it, side by side from the left of this area. */
    public static List<Widget> layOut(EditorContext editor, Rect area) {
        return SegmentedChoice.layOut(options(editor), area);
    }

    /** A segment for each dimension. */
    private static List<SegmentedChoice.Option> options(EditorContext editor) {
        return Arrays.stream(Dimension.values()).map(dimension -> option(editor, dimension)).toList();
    }

    private static SegmentedChoice.Option option(EditorContext editor, Dimension dimension) {
        Icon plain = DimensionPictures.of(dimension);
        Icon flat = Icon.badged(plain, "badge_flat");
        Component name = DimensionPictures.name(dimension);
        return new SegmentedChoice.Option((canvas, x, y) -> (hasOwnStack(editor, dimension) ? flat : plain)
                .draw(canvas, x, y), () -> name, editor.textWidth(name, TextStyle.STRONG),
                () -> editor.shown().edited() == dimension, () -> editor.choose(dimension),
                () -> tooltip(editor, dimension));
    }

    /**
     * A tab's tooltip: the dimension's name, then whether it is flat or as the game makes it, or which mod or data pack
     * overrides it; a flat one also says whose settings it undoes.
     */
    private static List<Component> tooltip(EditorContext editor, Dimension dimension) {
        Component name = DimensionPictures.name(dimension);
        boolean flat = hasOwnStack(editor, dimension);
        boolean packs = dimension != Dimension.OVERWORLD && editor.packDecides(dimension);
        if (!flat) {
            return List.of(name, packs ? overriding(editor, dimension)
                    : Component.translatable("flatgen.dimension.game_made"));
        }
        Component layers = Component.translatable("flatgen.dimension.flat");
        return editor.packMaking(dimension).filter(pack -> packs)
                .map(pack -> List.<Component>of(name, layers,
                        Component.translatable("flatgen.dimension.pack_undone", pack)))
                .orElseGet(() -> List.of(name, layers));
    }

    /** That a mod or data pack overrides this dimension, by its name where it is known. */
    static Component overriding(EditorContext editor, Dimension dimension) {
        Component name = DimensionPictures.name(dimension);
        return editor.packMaking(dimension)
                .map(pack -> Component.translatable("flatgen.dimension.pack_name", pack, name))
                .orElseGet(() -> Component.translatable("flatgen.dimension.pack_decides", name));
    }

    /** That making this dimension flat undoes what the mod or data pack overriding it set. */
    static Component undoing(EditorContext editor, Dimension dimension) {
        return editor.packMaking(dimension)
                .map(pack -> Component.translatable("flatgen.dimension.pack_undo", pack))
                .orElseGet(() -> Component.translatable("flatgen.dimension.pack_undo_unnamed"));
    }

    /** Whether the Nether or End has a stack of its own; the overworld always has, and wears no badge for it. */
    private static boolean hasOwnStack(EditorContext editor, Dimension dimension) {
        return dimension != Dimension.OVERWORLD && editor.shown().preset().stack(dimension).isPresent();
    }
}
