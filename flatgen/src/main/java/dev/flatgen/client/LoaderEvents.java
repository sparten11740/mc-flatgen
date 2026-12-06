package dev.flatgen.client;

import dev.flatgen.library.client.DefaultPresets;
import dev.flatgen.options.FirstStarts;
import dev.flatgen.states.StatedWorlds;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.MinecraftServer;

/**
 * The loader events Flatgen answers, which each loader's platform half forwards here as its loader tells it, so that a
 * half adapts its loader and names none of Flatgen's features.
 */
public final class LoaderEvents {
    private LoaderEvents() {
    }

    /** A screen has opened and been laid out: the default preset (F12) and stated layers (F34) watch Create World. */
    public static void screenOpened(Screen screen) {
        DefaultPresets.screenOpened(screen);
        StatedWorlds.screenOpened(screen);
    }

    /** The integrated server has its worlds loaded and its spawn ready: the world just created gets its first start. */
    public static void serverStarted(MinecraftServer server) {
        FirstStarts.serverStarted(server);
    }
}
