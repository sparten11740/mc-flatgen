package dev.flatgen.states;

import dev.flatgen.Flatgen;
import dev.flatgen.mc.DataPacks;
import dev.flatgen.packs.PackFolders;
import dev.flatgen.states.rules.StatePack;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;

/**
 * Flatgen's world data pack among the data packs of the world on a Create World screen (F34), put in and
 * taken out through the screen's data-pack folder as the game reloads them. A pack the game refuses leaves the folder,
 * which the world would otherwise take along.
 */
final class WorldPack {
    private WorldPack() {
    }

    /** The id of Flatgen's pack among the world's data packs, if it has one. */
    static Optional<String> in(WorldCreationContext context) {
        return DataPacks.enabled(context).stream().filter(StatePack::isPackId).findFirst();
    }

    /** Whether the world has this pack among its data packs. */
    static boolean has(WorldCreationContext context, String id) {
        return DataPacks.enabled(context).contains(id);
    }

    /**
     * Puts the pack among the world's data packs in place of an earlier one of Flatgen's and has the game reload them;
     * runs {@code onFailure}, which shows a screen, should that not go through.
     */
    static void add(CreateWorldScreen screen, StatePack.Folder pack, Runnable onFailure) {
        DataPacks.creationPacks(screen).filter(packs -> wrote(packs.folder(), pack)).ifPresentOrElse(
                packs -> packs.select(Predicate.not(StatePack::isPackId), Optional.of(pack.id()),
                        () -> refused(packs.folder(), onFailure)),
                onFailure);
    }

    /** Move the existing pack above a new override without rewriting or deleting its files. */
    static void prioritize(CreateWorldScreen screen, String id, Runnable onFailure) {
        DataPacks.creationPacks(screen).ifPresentOrElse(
                packs -> packs.select(existing -> !existing.equals(id), Optional.of(id), onFailure), onFailure);
    }

    /**
     * Takes Flatgen's packs out of the world's data packs and has the game reload them; runs {@code onFailure}, which
     * shows a screen, should that not go through.
     */
    static void remove(CreateWorldScreen screen, Runnable onFailure) {
        DataPacks.creationPacks(screen).filter(packs -> deleted(packs.folder())).ifPresentOrElse(
                packs -> packs.select(Predicate.not(StatePack::isPackId), Optional.empty(), onFailure), onFailure);
    }

    /**
     * Deletes Flatgen's packs from the screen's data-pack folder once the world no longer uses them, as the world it
     * creates would otherwise take them along, turned off.
     */
    static void discard(CreateWorldScreen screen) {
        DataPacks.creationPacks(screen).ifPresent(packs -> deleted(packs.folder()));
    }

    private static void refused(Path folder, Runnable onFailure) {
        deleted(folder);
        onFailure.run();
    }

    /** Writes the pack into the folder in place of Flatgen's earlier ones; whether that went through. */
    private static boolean wrote(Path folder, StatePack.Folder pack) {
        try {
            PackFolders.replace(folder, StatePack::isFolder, pack.name(), pack.files());
            return true;
        } catch (IOException failed) {
            Flatgen.LOGGER.warn("Flatgen could not write the world data pack into {}", folder, failed);
            deleted(folder);
            return false;
        }
    }

    /** Deletes Flatgen's packs from the folder; whether that went through. */
    private static boolean deleted(Path folder) {
        try {
            PackFolders.delete(folder, StatePack::isFolder);
            return true;
        } catch (IOException failed) {
            Flatgen.LOGGER.warn("Flatgen could not take its world data pack out of {}", folder, failed);
            return false;
        }
    }
}
