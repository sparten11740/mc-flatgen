package dev.flatgen.platform.neoforge;

import dev.flatgen.Flatgen;
import dev.flatgen.client.LoaderEvents;
import dev.flatgen.compat.blockpilot.BlockpilotSupport;
import dev.flatgen.platform.ClientPlatform;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Flatgen's entry point on NeoForge. Flatgen is a client mod, so NeoForge constructs it on the client only. */
@Mod(value = Flatgen.MOD_ID, dist = Dist.CLIENT)
public final class NeoForgeEntrypoint {
    public NeoForgeEntrypoint() {
        ClientPlatform.install(new NeoForgeClientPlatform());
        NeoForge.EVENT_BUS.addListener(NeoForgeEntrypoint::serverStarted);
        NeoForge.EVENT_BUS.addListener(NeoForgeEntrypoint::screenOpened);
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
