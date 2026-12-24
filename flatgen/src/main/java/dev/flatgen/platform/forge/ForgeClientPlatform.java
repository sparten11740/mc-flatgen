package dev.flatgen.platform.forge;

import dev.flatgen.platform.ClientPlatform;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;

/** Forge's answers to what Flatgen's shared code asks of the loader. */
final class ForgeClientPlatform implements ClientPlatform {
    @Override
    public String modName(String namespace) {
        return ModList.get().getModContainerById(namespace)
                .map(container -> container.getModInfo().getDisplayName()).orElse(namespace);
    }

    /** Forge opens a mod file's own pack under the file's name. */
    @Override
    public Optional<String> modOfPack(String pack, String file) {
        return ModList.get().getModFiles().stream().filter(mods -> mods.getFile().getFileName().equals(pack))
                .findFirst().map(mods -> mods.getMods().stream().map(IModInfo::getDisplayName)
                        .collect(Collectors.joining(", ")));
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }
}
