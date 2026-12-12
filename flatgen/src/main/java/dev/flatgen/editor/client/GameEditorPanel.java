package dev.flatgen.editor.client;

import dev.flatgen.client.gui.Icon;
import dev.flatgen.client.gui.Look;
import dev.flatgen.client.gui.QuestionScreen;
import dev.flatgen.client.gui.TextButton;
import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.editor.client.panel.EditorContext;
import dev.flatgen.editor.client.panel.EditorLayout;
import dev.flatgen.editor.client.panel.EditorPanel;
import dev.flatgen.editor.client.panel.EditorRegion;
import java.util.List;
import net.minecraft.network.chat.Component;

/** In Advanced, a button at the aside's end opening the game's own Superflat editor on the layers as they are now. */
final class GameEditorPanel implements EditorPanel {
    @Override
    public void layOut(EditorContext editor, EditorLayout layout) {
        if (!editor.advanced()) {
            return;
        }
        Rect place = layout.flow(EditorRegion.ASIDE).line(EditorRegion.ASIDE.rowHeight());
        layout.add(EditorRegion.ASIDE, new TextButton(Icon.line("external"),
                Component.translatable("flatgen.editor.vanilla"), place, () -> open(editor)));
    }

    /**
     * Opens the game's editor, first asking while a layer has a block state (F34): the game's editor cannot show one,
     * and its Done would leave the layers without theirs.
     */
    private static void open(EditorContext editor) {
        if (!editor.shown().preset().hasStates()) {
            editor.openGameEditor();
            return;
        }
        editor.open(new QuestionScreen(editor.screen(), Icon.line("external"),
                Component.translatable("flatgen.editor.vanilla_question"),
                List.of(Component.translatable("flatgen.editor.vanilla_states")),
                new QuestionScreen.Answer(Icon.line("warning"), Component.translatable("flatgen.editor.vanilla_open"),
                        editor::openGameEditor),
                new QuestionScreen.Answer(Icon.line("arrow_left"),
                        Component.translatable("flatgen.editor.vanilla_stay")), Look.ButtonKind.DANGER));
    }
}
