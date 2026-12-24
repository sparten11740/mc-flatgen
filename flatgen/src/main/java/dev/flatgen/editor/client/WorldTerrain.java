package dev.flatgen.editor.client;

import dev.flatgen.client.gui.Icon;
import dev.flatgen.client.gui.Look;
import dev.flatgen.client.gui.QuestionScreen;
import dev.flatgen.mc.FlatSettings;
import dev.flatgen.mc.Screens;
import dev.flatgen.mc.WorldCreation;
import dev.flatgen.options.rules.WorldOption;
import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Preset;
import dev.flatgen.states.StatedWorlds;
import dev.flatgen.states.rules.StatedPresets;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;

/** The same terrain choice for Done, Create world and a default preset. */
public final class WorldTerrain {
    private WorldTerrain() {
    }

    /** Leave the editor and its edits intact until the player chooses which terrain to use. */
    public static void apply(Screen from, CreateWorldScreen screen, Preset preset, List<WorldOption> options,
            Consumer<CreateWorldScreen> then) {
        var context = WorldCreation.context(screen);
        if (!WorldCreation.packDecides(context, Dimension.OVERWORLD)) {
            apply(screen, preset, options, StatedWorlds.overrides(context, Dimension.OVERWORLD), then);
            return;
        }
        Screens.show(new QuestionScreen(from, Icon.FLATGEN, Component.translatable("flatgen.conflict.title"),
                List.of(Component.translatable("flatgen.conflict.message")),
                new QuestionScreen.Answer(Icon.line("check"), Component.translatable("flatgen.conflict.use"),
                        () -> apply(screen, preset, options, true, then)),
                new QuestionScreen.Answer(Icon.line("cross"), Component.translatable("flatgen.conflict.keep"),
                        () -> skip(screen, preset, options, then)), Look.ButtonKind.PRIMARY));
    }

    private static void skip(CreateWorldScreen screen, Preset preset, List<WorldOption> options,
            Consumer<CreateWorldScreen> then) {
        var context = WorldCreation.context(screen);
        Preset previous = StatedWorlds.read(FlatSettings.toPreset(context), context.worldgenLoadContext());
        apply(screen, StatedPresets.skipOverworld(preset, previous), options, false, then);
    }

    private static void apply(CreateWorldScreen screen, Preset preset, List<WorldOption> options, boolean filter,
            Consumer<CreateWorldScreen> then) {
        if (!StatedWorlds.apply(screen, preset, WorldCreation.context(screen).worldgenLoadContext(), options,
                filter, then) && Screens.current() != screen) {
            Screens.show(screen);
        }
    }
}
