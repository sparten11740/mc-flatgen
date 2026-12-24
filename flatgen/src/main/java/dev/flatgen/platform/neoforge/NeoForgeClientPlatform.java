package dev.flatgen.platform.neoforge;

import dev.flatgen.platform.ClientPlatform;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import net.neoforged.fml.ModList;

/** NeoForge's answers to what Flatgen's shared code asks of the loader. */
final class NeoForgeClientPlatform implements ClientPlatform {
    /** What NeoForge begins the id of a mod file's own pack with, before the ids of the file's mods. */
    private static final String MOD_PACK = "mod/";

    @Override
    public String modName(String namespace) {
        return ModList.get().getModContainerById(namespace)
                .map(container -> container.getModInfo().getDisplayName()).orElse(namespace);
    }

    @Override
    public Optional<String> modOfPack(String pack, String file) {
        if (!pack.startsWith(MOD_PACK)) {
            return Optional.empty();
        }
        List<String> mods = List.of(pack.substring(MOD_PACK.length()).split(","));
        return mods.stream().allMatch(this::isModLoaded)
                ? Optional.of(mods.stream().map(this::modName).collect(Collectors.joining(", "))) : Optional.empty();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }
}
