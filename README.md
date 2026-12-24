# <img src="flatgen/src/main/resources/assets/flatgen/icon.png" alt="" width="48" height="48" align="absmiddle"> Flatgen

[![release](https://github.com/sparten11740/mc-flatgen/actions/workflows/release.yml/badge.svg)](https://github.com/sparten11740/mc-flatgen/actions/workflows/release.yml)
[![tests](https://github.com/sparten11740/mc-flatgen/actions/workflows/tests.yml/badge.svg?branch=main)](https://github.com/sparten11740/mc-flatgen/actions/workflows/tests.yml?query=branch%3Amain)

A superflat world editor for Minecraft.

For my son, who can't read yet but has firm opinions about how many layers of dirt a world needs.

Flatgen replaces Minecraft's Superflat customization screen with a visual editor. Drag a layer, change its thickness,
or slip a sheet of diamonds under the grass. The preview updates as you go.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/screenshots/editor.png">
  <img src="docs/screenshots/flatgen.gif" alt="Adding a diamond layer under the grass, choosing a biome and seeing the same layers in the new world">
</picture>

Open Flatgen with **Create World → World Type: Superflat → Customize**.

- **Layers:** Drag & drop layers to reorder, increase a layer's size with ease, undo anything
- **Every block and biome:** Searchable & visualized as icons (including blocks added by mods)
- **Know your world before you make it:** A preview that renders your configuration
- **Presets:** Save your own presets, star the ones you like, pick a default to start from
- **Templates:** Ready-made worlds you adjust with a few sliders
- **Always day, always clear:** Saved with the preset, no more `/time set day` in every new world
- **Flat Nether and End:** Their own layers and biome, portals and the dragon work as usual
- **Works without reading:** Every button has an icon, keyboard and narrator supported

![The editor: the world drawn at the left, the layers as cards, the biome, its facts and the switches at the right](docs/screenshots/editor.png)

| Biomes by kind, each a little landscape | Presets: Your own and the built-in ones | Templates |
|---|---|---|
| ![The biome picker](docs/screenshots/biomes.png) | ![The preset library](docs/screenshots/library.png) | ![The templates](docs/screenshots/templates.png) |

| Every block, sorted by the creative inventory's tabs | A flat Nether and End |
|---|---|
| ![The block picker](docs/screenshots/blocks.png) | ![A flat Nether](docs/screenshots/nether.png) |

If something else controls the Overworld terrain, **Done** and **Create world** let you choose between
**Use my layers** and **Skip my layers**. Skipping keeps the other terrain and the game's structure setting.
Your Nether, End and game rule choices still apply. The choice applies only to this world. A Nether or End you make
flat replaces the one of another mod or data pack.

Worlds made with Flatgen open without the mod installed. If your layers replace another mod's or data pack's,
keep the included Flatgen data pack enabled so new terrain continues to match your layers.
When using advanced block states, such as changing the orientation of a layer of stairs or waterlogged slabs, the world
carries a small data pack of its own. The game will ask about experimental settings in that case when you create or open
it.

Mods and modpacks can add switches of their own, such as an airport at the spawn, as data files with no code:
[docs/world-options.md](docs/world-options.md). Modpacks can also bring their own presets and choose the one Superflat
starts with: [docs/pack-authors.md](docs/pack-authors.md).

Flatgen is a client mod for Minecraft 1.20.1 on Forge and Fabric, and for 1.21.1 (and 1.21 on NeoForge), 1.21.11,
26.1 (26.1.2 on NeoForge), 26.2, 26.3 and 26.4 on NeoForge and Fabric. The 26.4 Fabric jar also runs on 26.4.1.
`docs/backlog/` shows what is done and what is next.

Missing your Minecraft version, loader or language? Requests are welcome as a GitHub issue or a comment on CurseForge.

Licensed under either of Apache-2.0 or MIT, at your option.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
