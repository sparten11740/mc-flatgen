package dev.flatgen.platform.fabric;

import dev.flatgen.platform.ClientPlatform;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/** Fabric's answers to what Flatgen's shared code asks of the loader. */
final class FabricClientPlatform implements ClientPlatform {
    /** The id of the one pack Fabric API has for all mods on 1.20.1; later each mod's pack has the mod's id. */
    private static final String ALL_MODS = "fabric";

    @Override
    public String modName(String namespace) {
        return FabricLoader.getInstance().getModContainer(namespace)
                .map(container -> container.getMetadata().getName()).orElse(namespace);
    }

    /** In the pack of all mods the last mod with the file wins, as Fabric API reads it. */
    @Override
    public Optional<String> modOfPack(String pack, String file) {
        FabricLoader loader = FabricLoader.getInstance();
        Optional<ModContainer> owner = pack.equals(ALL_MODS)
                ? loader.getAllMods().stream().filter(mod -> mod.findPath(file).isPresent())
                        .reduce((earlier, later) -> later)
                : loader.getModContainer(pack);
        return owner.map(mod -> mod.getMetadata().getName());
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }
}
