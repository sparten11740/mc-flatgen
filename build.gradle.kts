// Each node applies what it needs; the plugin versions are pinned once here.
plugins {
    id("net.neoforged.moddev") version "2.0.148" apply false
    id("net.neoforged.moddev.legacyforge") version "2.0.148" apply false
    // Fabric Loom comes in two variants: the remapping one for the obfuscated releases up to 1.21.x and the plain one
    // for 26.1 and newer, which ship unobfuscated. Loom back-compat applies the right one to each Fabric node.
    id("net.fabricmc.fabric-loom-remap") version "1.19.7" apply false
    id("net.fabricmc.fabric-loom") version "1.19.7" apply false
    id("dev.kikugie.loom-back-compat") version "0.4.3" apply false
}

// Git runs the repository's own hooks (.githooks) once a clone's hooks path points there, which every build sees to,
// unless the clone or the machine already names hooks of its own.
if (rootDir.resolve(".git").exists()) {
    val hooksPath = providers.exec {
        commandLine("git", "config", "core.hooksPath")
        isIgnoreExitValue = true
    }.standardOutput.asText.get()
    if (hooksPath.isBlank()) {
        providers.exec {
            commandLine("git", "config", "core.hooksPath", ".githooks")
            isIgnoreExitValue = true
        }.result.get()
    }
}

tasks.named<Wrapper>("wrapper") {
    distributionType = Wrapper.DistributionType.BIN
}
