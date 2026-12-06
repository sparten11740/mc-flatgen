package dev.flatgen.platform.forge;

import dev.flatgen.client.LoaderEvents;
import dev.flatgen.compat.blockpilot.BlockpilotSupport;
import dev.flatgen.platform.ClientPlatform;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.ModList;

/** Flatgen on a Forge client: the loader's answers, the game's events it listens to, and Blockpilot when it's there. */
final class ForgeClient {
    private ForgeClient() {
    }

    /** Installs the loader's answers and listens to the game's events. */
    static void start() {
        ClientPlatform.install(new ForgeClientPlatform());
        MinecraftForge.EVENT_BUS.addListener(ForgeClient::serverStarted);
        MinecraftForge.EVENT_BUS.addListener(ForgeClient::screenOpened);
        ModList.get().getModContainerById(BlockpilotSupport.MOD_ID)
                .ifPresent(blockpilot -> BlockpilotSupport.installed(blockpilot.getModInfo().getVersion().toString()));
    }

    /** Tells Flatgen of a server that started. */
    private static void serverStarted(ServerStartedEvent event) {
        LoaderEvents.serverStarted(event.getServer());
    }

    /** Tells Flatgen of a screen that opened. */
    private static void screenOpened(ScreenEvent.Init.Post event) {
        LoaderEvents.screenOpened(event.getScreen());
    }
}
