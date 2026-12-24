package dev.flatgen.editor.client;

import dev.flatgen.client.gui.Canvas;
import dev.flatgen.client.gui.Caption;
import dev.flatgen.client.gui.Chip;
import dev.flatgen.client.gui.FlatgenScreen;
import dev.flatgen.client.gui.Icon;
import dev.flatgen.client.gui.Label;
import dev.flatgen.client.gui.Look;
import dev.flatgen.client.gui.ScrollGroup;
import dev.flatgen.client.gui.Surface;
import dev.flatgen.client.gui.TextButton;
import dev.flatgen.client.gui.TextStyle;
import dev.flatgen.client.gui.Toggle;
import dev.flatgen.client.gui.Widget;
import dev.flatgen.client.gui.WidgetGroup;
import dev.flatgen.client.gui.rules.Modifiers;
import dev.flatgen.client.gui.rules.PageFrame;
import dev.flatgen.client.gui.rules.Rect;
import dev.flatgen.config.SettingsFile;
import dev.flatgen.dimensions.client.DimensionTabs;
import dev.flatgen.editor.client.panel.EditorContext;
import dev.flatgen.editor.client.panel.EditorLayout;
import dev.flatgen.editor.client.panel.EditorPanel;
import dev.flatgen.editor.client.panel.EditorRegion;
import dev.flatgen.editor.client.panel.PanelSizes;
import dev.flatgen.editor.rules.Edit;
import dev.flatgen.editor.rules.EditorState;
import dev.flatgen.editor.rules.History;
import dev.flatgen.editor.rules.World;
import dev.flatgen.facts.client.FactMarkers;
import dev.flatgen.layers.client.ColumnWidget;
import dev.flatgen.layers.client.LayerHolds;
import dev.flatgen.mc.BlockUpdates;
import dev.flatgen.mc.DataPacks;
import dev.flatgen.mc.FlatSettings;
import dev.flatgen.mc.Screens;
import dev.flatgen.mc.WorldCreation;
import dev.flatgen.options.InstalledOptions;
import dev.flatgen.options.OptionSessions;
import dev.flatgen.options.rules.WorldOption;
import dev.flatgen.platform.ClientPlatform;
import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Preset;
import dev.flatgen.states.StatedWorlds;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

/**
 * Flatgen's superflat editor, opened by Customize, laid out as on the design canvas (docs/design/simple-editor.md):
 * a header with the title, the dimensions, the tools of the panels that go there and the Advanced switch; the world
 * from the side on the left, the layers in the middle, the world's settings on the right, scrolling when they do not
 * fit; and a footer with undo and redo, Cancel and Done. The panels of {@link EditorPanels} that show place their
 * widgets in these {@link EditorRegion}s. Every change is a step to undo. Done applies the preset to the Create World
 * screen; Cancel leaves it.
 */
public final class EditorScreen extends FlatgenScreen {
    /** The Advanced switch's picture. */
    private static final Icon ADVANCED = Icon.line("advanced");
    /** The width of a region without an end, in GUI pixels, for measuring what panels place in it. */
    private static final int UNBOUNDED = 100_000;
    /** Space between the header's picture and the title, in GUI pixels. */
    private static final int TITLE_GAP = 4;
    /** How wide the world on the left and the settings on the right are, in GUI pixels. */
    private static final int WORLD_WIDTH = 127;
    private static final int ASIDE_WIDTH = 152;
    /** Space between the bar above the layers and the layers, in GUI pixels. */
    private static final int BAR_GAP = 7;
    /** Space inside the world's panel beside and below the column, in GUI pixels. */
    private static final int WORLD_PADDING = 8;
    /** The icon of the preset the editor starts from, which the world's settings do not carry. */
    private static final String ICON = "minecraft:grass_block";
    /**
     * Whether the editor shows everything, for adults who build flat worlds, rather than the simple view a child can
     * work out; kept in the player's settings, so it stays as they left it.
     */
    private boolean advanced = SettingsFile.read().advanced();

    private final CreateWorldScreen parent;
    private final WorldCreationContext context;
    /** Each dimension's world, which its stack stands in. */
    private final Map<Dimension, World> worlds = new EnumMap<>(Dimension.class);
    /** The name of the mod or data pack that makes a dimension, looked up once, as that opens every pack. */
    private final Map<Dimension, Optional<Component>> makers = new EnumMap<>(Dimension.class);
    private final History history;
    /** The world options installed, read once as the editor opens. */
    private final List<WorldOption> worldOptions;
    private final Context editor = new Context();
    private Edit previewed;
    /** What the last copy or paste said, until the next change; null for nothing. */
    private Component message;
    private ColumnWidget column;
    /** What the widgets were last laid out for. */
    private Layout laidOutFor;

    public EditorScreen(CreateWorldScreen parent, WorldCreationContext context) {
        super(Component.translatable("flatgen.editor.title"));
        this.parent = parent;
        this.context = context;
        BlockUpdates.forget();
        for (Dimension dimension : Dimension.values()) {
            DimensionType type = WorldCreation.dimensionType(context, dimension);
            worlds.put(dimension, new World(type.minY(), type.height()));
        }
        this.worldOptions = InstalledOptions.load();
        Preset preset = OptionSessions.shown(parent, StatedWorlds.read(FlatSettings.toPreset(context),
                context.worldgenLoadContext()).withIcon(ICON), worldOptions);
        this.history = new History(EditorState.of(preset));
    }

    /** What the editor shows, with a change being dragged made on it. */
    public EditorState shown() {
        return editor.shown();
    }

    /** The Y of the edited dimension's floor, where the bottom layer starts. */
    public int worldBottom() {
        return world().floor();
    }

    /** The column, as last laid out. */
    public ColumnWidget column() {
        return column;
    }

    /** The header, the world, the regions the panels fill and the footer, for a screen this big. */
    @Override
    protected List<Widget> layOut(int width, int height) {
        Frame frame = new Frame(width, height);
        laidOutFor = layoutKey();
        EditorLayout laid = frame.layOut(frame.aside.y());
        List<Widget> widgets = new ArrayList<>(header(frame, laid));
        widgets.add(new WidgetGroup(worldWidgets(frame.world, laid)));
        widgets.add(new WidgetGroup(layersWidgets(frame.layers, laid)));
        widgets.add(new ScrollGroup(frame.aside, frame::aside));
        widgets.add(new WidgetGroup(footer(frame, laid)));
        return widgets;
    }

    /** The frame's lines; the title is a widget beside the header's picture. */
    @Override
    protected void drawBehind(Canvas canvas) {
        drawFrameLines(canvas);
    }

    /** The title, the dimensions in the middle, the panels' tools after them and the Advanced switch at the right. */
    private List<Widget> header(Frame frame, EditorLayout laid) {
        Component advancedLabel = Component.translatable("flatgen.editor.advanced");
        List<Widget> widgets = new ArrayList<>();
        int titleX = PageFrame.MARGIN + Icon.SIZE + TITLE_GAP;
        widgets.add(new Label(Icon.FLATGEN, Component.empty(), new Rect(PageFrame.MARGIN,
                (PageFrame.HEADER - Icon.SIZE) / 2, Icon.SIZE, Icon.SIZE)));
        widgets.add(new Caption(() -> title, new Rect(titleX, 0, frame.tabs.x() - titleX, PageFrame.HEADER),
                TextStyle.TITLE, Look.TEXT));
        widgets.add(new WidgetGroup(DimensionTabs.layOut(editor, frame.tabs)));
        widgets.add(new WidgetGroup(laid.widgets(EditorRegion.HEADER)));
        widgets.add(new Toggle(ADVANCED, advancedLabel, frame.advanced, () -> advanced,
                this::turnAdvancedOver, () -> true,
                () -> List.of(advancedLabel, Component.translatable("flatgen.editor.advanced_tip"))));
        return widgets;
    }

    /** The world's panel with the column below the chips over it, or what a dimension without layers shows there. */
    private List<Widget> worldWidgets(Rect world, EditorLayout laid) {
        List<Widget> widgets = new ArrayList<>(List.of(new Surface(Look.PANEL, world)));
        int columnTop = world.y() + Chip.clearBelow();
        Rect space = new Rect(world.x() + WORLD_PADDING, columnTop, world.width() - 2 * WORLD_PADDING,
                world.bottom() - WORLD_PADDING - columnTop);
        column = new ColumnWidget(editor, space, FactMarkers.of(editor));
        if (editor.shown().stack().isPresent()) {
            widgets.add(column);
        }
        widgets.addAll(laid.widgets(EditorRegion.WORLD));
        return widgets;
    }

    /** The heading and the bar above the layers, and the layers. */
    private static List<Widget> layersWidgets(Rect layers, EditorLayout laid) {
        List<Widget> widgets = new ArrayList<>();
        widgets.add(new Caption(() -> Component.translatable("flatgen.editor.layers"), new Rect(layers.x(),
                layers.y(), layers.width(), EditorRegion.LAYERS_BAR.rowHeight()), TextStyle.TITLE, Look.TEXT));
        widgets.addAll(laid.widgets(EditorRegion.LAYERS_BAR));
        widgets.addAll(laid.widgets(EditorRegion.LAYERS));
        return widgets;
    }

    /** Undo, redo and what the panels place at the left; Cancel, Done and Create world at the right. */
    private List<Widget> footer(Frame frame, EditorLayout laid) {
        Icon cross = Icon.line("cross");
        Icon check = Icon.line("check");
        Icon play = Icon.line("play");
        Component create = Component.translatable("flatgen.editor.create_world");
        List<Rect> actions = frame.page.actions(actionWidth(cross, CommonComponents.GUI_CANCEL),
                actionWidth(check, CommonComponents.GUI_DONE), actionWidth(play, create));
        List<Widget> widgets = new ArrayList<>(laid.widgets(EditorRegion.FOOTER));
        widgets.add(new TextButton(cross, CommonComponents.GUI_CANCEL, actions.get(0), this::onClose));
        widgets.add(new TextButton(check, CommonComponents.GUI_DONE, actions.get(1), this::done));
        widgets.add(new TextButton(play, () -> create, actions.get(2), this::createWorld, () -> true,
                () -> List.of(create, Component.translatable("flatgen.editor.create_world_tip")))
                .kind(Look.ButtonKind.PRIMARY));
        return widgets;
    }

    /** Where the editor's parts and regions are on a screen this big, and the panels laid out in them. */
    private final class Frame {
        private final Rect world;
        private final Rect layers;
        private final Rect aside;
        private final Rect tabs;
        private final Rect advanced;
        private final PageFrame page;
        private final Map<EditorRegion, Rect> areas = new EnumMap<>(EditorRegion.class);

        Frame(int width, int height) {
            page = new PageFrame(width, height);
            Rect body = page.body();
            world = new Rect(body.x(), body.y(), WORLD_WIDTH, body.height());
            aside = new Rect(body.right() - ASIDE_WIDTH, body.y(), ASIDE_WIDTH, body.height());
            layers = new Rect(world.right() + PageFrame.GAP, body.y(), aside.x() - 2 * PageFrame.GAP - world.right(),
                    body.height());
            int controlTop = (PageFrame.HEADER - DimensionTabs.HEIGHT) / 2;
            int switchWidth = Toggle.width(ADVANCED, textWidth(Component.translatable("flatgen.editor.advanced")));
            advanced = new Rect(width - PageFrame.MARGIN - switchWidth, controlTop, switchWidth, DimensionTabs.HEIGHT);
            int tabsWidth = DimensionTabs.width(editor);
            int titleRight = PageFrame.MARGIN + Icon.SIZE + TITLE_GAP + textWidth(title, TextStyle.TITLE);
            int toolsX = Math.max(titleRight + tabsWidth + 2 * PageFrame.GAP,
                    advanced.x() - PanelSizes.GAP - headerToolsWidth());
            int latest = toolsX - PageFrame.GAP - tabsWidth;
            int tabsX = Math.max(titleRight + PageFrame.GAP, Math.min((width - tabsWidth) / 2, latest));
            tabs = new Rect(tabsX, controlTop, tabsWidth, DimensionTabs.HEIGHT);
            areas.put(EditorRegion.HEADER, new Rect(toolsX, (PageFrame.HEADER - EditorRegion.HEADER.rowHeight()) / 2,
                    advanced.x() - PanelSizes.GAP - toolsX, 0));
            int barHeight = EditorRegion.LAYERS_BAR.rowHeight();
            int barX = layers.x() + textWidth(Component.translatable("flatgen.editor.layers"), TextStyle.TITLE)
                    + PageFrame.GAP;
            areas.put(EditorRegion.LAYERS_BAR, new Rect(barX, layers.y(), layers.right() - barX, barHeight));
            areas.put(EditorRegion.LAYERS, new Rect(layers.x(), layers.y() + barHeight + BAR_GAP, layers.width(),
                    layers.height() - barHeight - BAR_GAP));
            areas.put(EditorRegion.WORLD, world);
            Rect footerRow = page.footerRow();
            areas.put(EditorRegion.FOOTER, new Rect(footerRow.x(), footerRow.y(), footerRow.width() / 2,
                    footerRow.height()));
        }

        /** Every panel that shows laid out with the aside's top here. */
        EditorLayout layOut(int asideTop) {
            Map<EditorRegion, Rect> placed = new EnumMap<>(areas);
            placed.put(EditorRegion.ASIDE, new Rect(aside.x(), asideTop, aside.width(), 0));
            EditorLayout layout = new EditorLayout(placed, EditorScreen.this::textWidth);
            shownPanels().forEach(panel -> panel.layOut(editor, layout));
            return layout;
        }

        /**
         * How wide the panels' tools in the header are, measured by laying the panels out once in regions without an
         * end, so the dimensions can make room for them on a narrow screen.
         */
        private int headerToolsWidth() {
            Map<EditorRegion, Rect> unbounded = new EnumMap<>(EditorRegion.class);
            for (EditorRegion region : EditorRegion.values()) {
                unbounded.put(region, new Rect(0, 0, UNBOUNDED, 0));
            }
            EditorLayout layout = new EditorLayout(unbounded, EditorScreen.this::textWidth);
            shownPanels().forEach(panel -> panel.layOut(editor, layout));
            return Math.max(0, layout.flow(EditorRegion.HEADER).rest().x() - PanelSizes.GAP);
        }

        /** The aside's widgets with its top here, as it scrolls. */
        ScrollGroup.Laid aside(int top) {
            EditorLayout layout = layOut(top);
            return new ScrollGroup.Laid(layout.widgets(EditorRegion.ASIDE), layout.flow(EditorRegion.ASIDE).bottom());
        }
    }

    @Override
    protected boolean shortcut(int keyCode, Modifiers modifiers) {
        for (EditorPanel panel : shownPanels()) {
            if (panel.shortcut(editor, keyCode, modifiers)) {
                return true;
            }
        }
        return false;
    }

    /** Files dropped on the editor go to the first panel that takes them. */
    @Override
    protected void filesDropped(List<Path> files) {
        for (EditorPanel panel : shownPanels()) {
            if (panel.filesDropped(editor, files)) {
                return;
            }
        }
    }

    @Override
    public void onClose() {
        Screens.show(parent);
    }

    /** The panels that show for what the editor holds now. */
    private List<EditorPanel> shownPanels() {
        return EditorPanels.ALL.stream().filter(panel -> panel.shows(editor)).toList();
    }

    /** The edited dimension's world. */
    private World world() {
        return worlds.get(history.current().edited());
    }

    /** What decides the widgets now. */
    private Layout layoutKey() {
        EditorState current = history.current();
        return new Layout(current.edited(), current.stack().isPresent(),
                current.layers().stream().map(layer -> layer.block() + layer.state()).toList(),
                LayerHolds.unsteady(current.layers()), shownPanels());
    }

    /**
     * Lays the widgets out again when a change decides other ones, as choosing a dimension does, dropping a drag's
     * preview, as the widget dragging is gone.
     */
    private void layOutAgainWhenNeeded() {
        if (!layoutKey().equals(laidOutFor)) {
            previewed = null;
            rebuildWidgets();
        }
    }

    /** Turns Advanced on or off, which lays the editor out again. */
    private void turnAdvancedOver() {
        advanced = !advanced;
        SettingsFile.write(SettingsFile.read().withAdvanced(advanced));
        rebuildWidgets();
    }

    /** Applies the preset; when the game takes the world's data packs again for it, it shows the parent itself. */
    private void done() {
        apply(screen -> {
        });
    }

    /** Applies the preset as Done does, then creates the world once it keeps it (F36). */
    private void createWorld() {
        apply(WorldCreation::create);
    }

    /**
     * Applies the preset to the world, closing the editor unless the game shows the Create World screen itself, then
     * does {@code then} once the world keeps it.
     */
    private void apply(Consumer<CreateWorldScreen> then) {
        WorldTerrain.apply(this, parent, history.current().preset(), worldOptions, then);
    }

    /** Opens the game's own editor on the layers as Flatgen has them now; its Cancel leaves the world as it was. */
    private void openVanilla() {
        FlatLevelGeneratorSettings edited = FlatSettings.toSettings(history.current().preset(),
                context.worldgenLoadContext());
        Screens.show(PresetEditors.VANILLA.createEditScreen(parent,
                WorldCreation.withFlatSettings(context, edited)));
    }

    /**
     * What decides the editor's widgets: the edited dimension, whose panels name it, whether it has a stack, which
     * decides the column, its layers' blocks and states, each a card whose state chip fits them (F34), which layers
     * wear the sign of one the game undoes (F37), and the panels that show.
     */
    private record Layout(Dimension edited, boolean stack, List<String> layers, List<Boolean> unsteady,
            List<EditorPanel> panels) {
    }

    /** What the column and the panels see of the editor: its history, with a dragged change shown until let go. */
    private final class Context implements EditorContext {
        @Override
        public EditorState shown() {
            return previewed == null ? history.current() : previewed.apply(history.current(), world());
        }

        @Override
        public World world() {
            return EditorScreen.this.world();
        }

        @Override
        public World world(Dimension dimension) {
            return worlds.get(dimension);
        }

        @Override
        public boolean packDecides(Dimension dimension) {
            return WorldCreation.packDecides(context, dimension)
                    || StatedWorlds.overrides(context, dimension) && packMaking(dimension).isPresent();
        }

        @Override
        public Optional<Component> packMaking(Dimension dimension) {
            return makers.computeIfAbsent(dimension, made -> DataPacks.makerOf(parent, made)
                    .map(maker -> ClientPlatform.get().modOfPack(maker.pack(), maker.file())
                            .<Component>map(Component::literal).orElse(maker.title())));
        }

        @Override
        public void apply(Edit edit) {
            history.apply(edit, world());
            message = null;
            layOutAgainWhenNeeded();
        }

        @Override
        public void select(int layer) {
            history.select(layer);
        }

        @Override
        public void choose(Dimension dimension) {
            history.choose(dimension);
            layOutAgainWhenNeeded();
        }

        @Override
        public void preview(Edit edit) {
            previewed = edit;
        }

        @Override
        public void commitPreview() {
            if (previewed != null) {
                apply(previewed);
                previewed = null;
            }
        }

        @Override
        public void undo() {
            history.undo();
            message = null;
            layOutAgainWhenNeeded();
        }

        @Override
        public void redo() {
            history.redo();
            message = null;
            layOutAgainWhenNeeded();
        }

        @Override
        public boolean canUndo() {
            return history.canUndo();
        }

        @Override
        public boolean canRedo() {
            return history.canRedo();
        }

        @Override
        public void say(Component text) {
            message = text;
        }

        @Override
        public Component message() {
            return message;
        }

        @Override
        public List<WorldOption> worldOptions() {
            return worldOptions;
        }

        @Override
        public HolderLookup.Provider registries() {
            return context.worldgenLoadContext();
        }

        @Override
        public FeatureFlagSet enabledFeatures() {
            return context.dataConfiguration().enabledFeatures();
        }

        @Override
        public Screen screen() {
            return EditorScreen.this;
        }

        @Override
        public void open(Screen screen) {
            Screens.show(screen);
        }

        @Override
        public void openGameEditor() {
            openVanilla();
        }

        @Override
        public int textWidth(Component text, TextStyle style) {
            return EditorScreen.this.textWidth(text, style);
        }

        @Override
        public boolean advanced() {
            return advanced;
        }
    }
}
