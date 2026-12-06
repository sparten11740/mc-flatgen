package dev.flatgen.client.gui;

import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.mc.Screens;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * A question before something that cannot be undone, as deleting a preset: a dialog over the screen it asks about,
 * with the picture of what Yes does, the title, the words, and No and Yes. Yes does it and goes back, unless doing it
 * showed another screen; No and Escape go back without.
 */
public final class QuestionScreen extends PanelScreen {
    /** How wide the dialog is at most, in GUI pixels. */
    private static final int DIALOG_WIDTH = 320;
    /** Space inside the dialog's edges, and between its parts, in GUI pixels. */
    private static final int PADDING = 14;
    private static final int GAP = 8;
    /** The height of No and Yes, in GUI pixels. */
    private static final int BUTTON_HEIGHT = 19;

    private final Icon picture;
    private final List<Component> words;
    private final Runnable yes;
    private final Answer yesAnswer;
    private final Answer noAnswer;

    /**
     * One of the question's two answers, as its button shows it.
     *
     * @param icon  the picture of what the answer does
     * @param label its words
     */
    public record Answer(Icon icon, Component label) {
    }
    /** The No button as last laid out, where the keyboard's focus starts, so Enter alone does nothing for good. */
    private Widget no;

    /**
     * Asks a question titled so, in these words, running {@code yes} and going back to {@code parent} on Yes; the
     * picture of what Yes does stands above the words, so a player who cannot read knows what they agree to.
     */
    public QuestionScreen(Screen parent, Icon picture, Component title, List<Component> words, Runnable yes) {
        this(parent, picture, title, words, yes, new Answer(Icon.line("check"), CommonComponents.GUI_YES),
                new Answer(Icon.line("cross"), CommonComponents.GUI_NO));
    }

    /** Asks so, its two answers pictured and named for what they do rather than Yes and No. */
    public QuestionScreen(Screen parent, Icon picture, Component title, List<Component> words, Runnable yes,
            Answer yesAnswer, Answer noAnswer) {
        super(title, parent);
        this.picture = picture;
        this.words = List.copyOf(words);
        this.yes = yes;
        this.yesAnswer = yesAnswer;
        this.noAnswer = noAnswer;
    }

    @Override
    protected int panelWidth() {
        return DIALOG_WIDTH;
    }

    @Override
    protected int padding() {
        return PADDING;
    }

    @Override
    protected String surface() {
        return Look.SHEET;
    }

    /** Its picture, title, words and answers, the words wrapped to this width. */
    @Override
    protected int contentHeight(int width) {
        return Icon.SIZE + TextStyle.TITLE.lineHeight() + wordsHeight(width) + BUTTON_HEIGHT + 3 * GAP;
    }

    /** The picture of what Yes does, the title, the words, then No and Yes at the right. */
    @Override
    protected ScrollGroup.Laid content(int left, int top, int width) {
        List<Component> lines = wrapped(width);
        int titleTop = top + Icon.SIZE + GAP;
        int wordsTop = titleTop + TextStyle.TITLE.lineHeight() + GAP;
        int buttonsY = wordsTop + wordsHeight(width) + GAP;
        int yesWidth = actionWidth(yesAnswer.icon(), yesAnswer.label());
        int noWidth = actionWidth(noAnswer.icon(), noAnswer.label());
        int yesX = left + width - yesWidth;
        Widget answerYes = new TextButton(yesAnswer.icon(), yesAnswer.label(), new Rect(yesX, buttonsY,
                yesWidth, BUTTON_HEIGHT), this::answerYes).kind(Look.ButtonKind.DANGER);
        no = new TextButton(noAnswer.icon(), noAnswer.label(), new Rect(yesX - GAP - noWidth, buttonsY,
                noWidth, BUTTON_HEIGHT), this::onClose);
        return new ScrollGroup.Laid(List.of(
                new Label(picture, Component.empty(), new Rect(left, top, Icon.SIZE, Icon.SIZE)),
                new Caption(this::getTitle, new Rect(left, titleTop, width, TextStyle.TITLE.lineHeight()),
                        TextStyle.TITLE, Look.TEXT),
                new TextLines(new Rect(left, wordsTop, width, wordsHeight(width)), () -> lines),
                new WidgetGroup(List.of(no, answerYes))), buttonsY + BUTTON_HEIGHT);
    }

    /** In the middle of the screen, as every dialog. */
    @Override
    protected Rect place(int screenWidth, int screenHeight, int panelWidth, int wanted) {
        return centered(screenWidth, screenHeight, panelWidth, wanted);
    }

    /** Only its answers close it, so a stray click does not answer for the player. */
    @Override
    protected boolean closesOnClickOutside() {
        return false;
    }

    /** The title and the question's words, as the narrator says them when the question opens. */
    @Override
    public Component getNarrationMessage() {
        List<Component> said = new ArrayList<>(List.of(getTitle()));
        said.addAll(words);
        return CommonComponents.joinForNarration(said.toArray(Component[]::new));
    }

    @Override
    protected Optional<Widget> firstFocus() {
        return Optional.ofNullable(no);
    }

    private int wordsHeight(int width) {
        return TextLines.height(wrapped(width).size(), TextStyle.BODY.lineHeight());
    }

    /** The question's words in lines no wider than this. */
    private List<Component> wrapped(int lineWidth) {
        return words.stream().flatMap(line -> wrapped(line, lineWidth).stream()).toList();
    }

    /** Does what was asked, then goes back, unless doing it already showed another screen. */
    private void answerYes() {
        yes.run();
        if (Screens.current() == this) {
            onClose();
        }
    }
}
