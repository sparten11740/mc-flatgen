package dev.flatgen.editor.client;

import dev.flatgen.client.gui.Icon;
import dev.flatgen.client.gui.Notice;
import dev.flatgen.client.gui.TextStyle;
import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.editor.client.panel.EditorContext;
import dev.flatgen.editor.client.panel.EditorLayout;
import dev.flatgen.editor.client.panel.EditorPanel;
import dev.flatgen.editor.client.panel.EditorRegion;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * By Done, while a layer has a block state (F34): a notice that the world gets a data pack, its tooltip that the game
 * then asks about experimental settings on creating and opening the world.
 */
final class StatesNoticePanel implements EditorPanel {
    /** Shown for every dimension, while any layer of the preset has a block state. */
    @Override
    public boolean shows(EditorContext editor) {
        return editor.shown().preset().hasStates();
    }

    /** The notice after undo and redo in the footer, as wide as its words, the message line after it. */
    @Override
    public void layOut(EditorContext editor, EditorLayout layout) {
        Component words = Component.translatable("flatgen.editor.states_notice");
        int room = layout.flow(EditorRegion.FOOTER).rest().width();
        Rect row = layout.flow(EditorRegion.FOOTER)
                .next(Math.min(room, Notice.width(editor.textWidth(words, TextStyle.BODY))));
        Rect place = new Rect(row.x(), row.y() + (row.height() - Icon.SIZE) / 2, row.width(), Icon.SIZE);
        layout.add(EditorRegion.FOOTER, new Notice(Icon.line("info"), words,
                List.of(words, Component.translatable("flatgen.editor.states_notice_tip")), place));
    }
}
