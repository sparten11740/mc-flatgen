package dev.flatgen.mc;

import dev.flatgen.packs.rules.PackFiles;
import net.minecraft.SharedConstants;
import net.minecraft.WorldVersion;
import net.minecraft.server.packs.PackType;
//? if >=1.21.11 {
/*import net.minecraft.server.packs.metadata.pack.PackFormat;
*///?}

/** The data packs Flatgen writes, as this version takes them. */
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
}
