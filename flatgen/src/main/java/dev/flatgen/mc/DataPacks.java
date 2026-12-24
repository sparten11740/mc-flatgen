package dev.flatgen.mc;

import dev.flatgen.packs.rules.PackFiles;
import dev.flatgen.preset.rules.Dimension;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.SharedConstants;
import net.minecraft.WorldVersion;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
//? if >=1.21.11 {
/*import net.minecraft.server.packs.metadata.pack.PackFormat;
*///?}

/**
 * The data packs Flatgen writes, as this version takes them, and those of the world on the Create World screen, which
 * the screen's own data-pack folder and reload change, as access wideners and transformers open them (F34;
 * docs/plan.md decision 2.3).
 */
public final class DataPacks {
    private DataPacks() {
    }

    /** This version's resource and data pack formats, as the game itself gives them. */
    public static PackFiles.Formats packFormats() {
        WorldVersion version = SharedConstants.getCurrentVersion();
        //? if >=1.21.11 {
        /*PackFormat data = version.packVersion(PackType.SERVER_DATA);
        return new PackFiles.Formats(version.packVersion(PackType.CLIENT_RESOURCES).major(), data.major(),
                data.minor());
        *///?} else {
        return new PackFiles.Formats(version.getPackVersion(PackType.CLIENT_RESOURCES),
                version.getPackVersion(PackType.SERVER_DATA), 0);
        //?}
    }

    /** The ids of the data packs of the world on the screen. */
    public static List<String> enabled(WorldCreationContext context) {
        return context.dataConfiguration().dataPacks().getEnabled();
    }

    /** The screen's data-pack folder and the packs it offers; none when the screen has no folder. */
    public static Optional<CreationPacks> creationPacks(CreateWorldScreen screen) {
        return Optional.ofNullable(screen.getDataPackSelectionSettings(
                WorldCreation.context(screen).dataConfiguration()))
                .map(selection -> new CreationPacks(screen, selection.getFirst(), selection.getSecond()));
    }

    /**
     * The pack whose copy of a data file the game uses.
     *
     * @param pack  its id as opened, which for a mod's pack each loader gives its own way
     * @param title how the Data Packs screen names it
     * @param file  the file's path in it, as {@code data/minecraft/dimension/the_nether.json}
     */
    public record Holder(String pack, Component title, String file) {
    }

    /** The mod or data pack that makes this dimension of the world on the screen, where one is found. */
    public static Optional<Holder> makerOf(CreateWorldScreen screen, Dimension dimension) {
        ResourceLocation file = FileToIdConverter.json("dimension")
                .idToFile(WorldTypes.stemKey(dimension).location());
        return creationPacks(screen).flatMap(packs -> holderOf(packs.repository, file));
    }

    /** The selected pack whose copy of this data file the game uses: the last one that has it. */
    public static Optional<Holder> holderOf(PackRepository repository, ResourceLocation file) {
        String path = "data/" + file.getNamespace() + "/" + file.getPath();
        Optional<Holder> holder = Optional.empty();
        for (PackResources opened : repository.openAllSelected()) {
            try (PackResources pack = opened) {
                if (pack.getResource(PackType.SERVER_DATA, file) != null) {
                    String id = pack.packId();
                    Component title = Optional.ofNullable(repository.getPack(id)).map(Pack::getTitle)
                            .orElseGet(() -> Component.literal(id));
                    holder = Optional.of(new Holder(id, title, path));
                }
            }
        }
        return holder;
    }

    /**
     * A Create World screen's data-pack folder, whose packs the game copies into the world it creates, and the packs
     * the screen offers, those of the world selected, as its Data Packs screen uses them.
     */
    public static final class CreationPacks {
        private final CreateWorldScreen screen;
        private final Path folder;
        private final PackRepository repository;

        private CreationPacks(CreateWorldScreen screen, Path folder, PackRepository repository) {
            this.screen = screen;
            this.folder = folder;
            this.repository = repository;
        }

        /** The folder, in which a pack written becomes one the screen offers. */
        public Path folder() {
            return folder;
        }

        /**
         * Has the world use those of its packs that are kept and the added one, as the folder holds them now, and the
         * game reload them as its Data Packs screen does: it shows its own working screen, then the Create World
         * screen again. Runs {@code onFailure}, which shows a screen, should the game refuse them.
         */
        public void select(Predicate<String> kept, Optional<String> added, Runnable onFailure) {
            repository.reload();
            List<String> selected = new ArrayList<>(repository.getSelectedIds().stream().filter(kept).toList());
            added.ifPresent(selected::add);
            repository.setSelected(selected);
            if (added.isPresent() && (!repository.getSelectedIds().contains(added.get())
                    || enabled(WorldCreation.context(screen)).equals(List.copyOf(repository.getSelectedIds())))) {
                onFailure.run();
                return;
            }
            screen.tryApplyNewDataPacks(repository, false, refused -> onFailure.run());
        }
    }
}
