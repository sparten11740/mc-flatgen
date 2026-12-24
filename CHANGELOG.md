# Changelog

What changed for players in each release, in a few lines a player reads. A release's notes on CurseForge and GitHub
are its section here ([docs/release/releasing.md](docs/release/releasing.md)).

## 1.7.0 (2026-12-24)

- If another mod or data pack changes the Nether or the End, Flatgen now names it and lets you make the dimension flat
  anyway

## 1.6.0 (2026-12-17)

- Added support for Minecraft 26.4 on Fabric and NeoForge. The Fabric jar also works on 26.4.1.
- Fixed typing in block and biome searches and other text fields on Minecraft 26.3 and later.

## 1.5.0 (2026-12-12)

- If another mod replaces Superflat terrain, Flatgen now asks whether to keep your layers for that world

## 1.4.0 (2026-12-08)

- Layers the game would break or change later, such as snow on stairs, now show a warning sign
- Long tooltips now wrap

## 1.3.0 (2026-12-06)

- Layers can keep block states, such as stairs facing a way or waterlogged slabs
- New Create world button in the editor
- Tidier buttons and icons
- Copy improvements & other UI nits

## 1.2.0 (2026-12-04)

- Now also runs on Minecraft 1.21 with NeoForge

## 1.1.1 (2026-11-22)

- Removed the duplicate layer preview, which could get stuck

## 1.1.0 (2026-11-22)

- "No slimes" get's an easier to understand CTA that shows only while slimes can spawn at the surface; it raises the
  ground out of their reach.
- Duplicate layer preview now takes the space in which it will be placed
- Active/hover styles are now better distinguished
- Improved pictures & icons
- Biomes are now selected with a single click, no longer requiring to confirm
- Mod filter becomes a menu from which the mods can be selected
- Preset names are now changed on typing/blur and no longer require explicit confirmation
- Copy improvements & other UI nits

## 1.0.0 (2026-11-22)

Flatgen's first release, for Minecraft 1.20.1 on Forge and Fabric, and for 1.21.1, 1.21.11, 26.1 (26.1.2 on
NeoForge), 26.2 and 26.3 on NeoForge and Fabric. Create World → World Type: Superflat → Customize opens Flatgen in
place of the game's screen:

- **Layers as cards beside the world they make:** the world drawn at the left in proportion, the layers as cards
  with their block, how thick they are in squares, and + and −; New layer above the cards, or Insert, adds one from
  the block picker; drag a card by any part of it to move it, or a layer's edge in the world to make it deeper; undo
  and redo everything.
- **Simple, or Advanced:** Advanced, remembered between games, adds the Y levels, thicknesses to type, structures,
  the game's superflat code copied and pasted with the wrong part named, and the game's own editor.
- **Every block and biome, modded ones too,** as pictures you search, filter by mod and star; blocks sorted by the
  creative inventory's tabs, biomes by kind, each biome painted as a little landscape with what it does to the world
  in words; hints for layers that fall or slow the game.
- **Know the world before you make it:** the surface's height, rain, snow or sun there, whether slimes and monsters
  spawn, and lines on the column where snow starts and slimes stop.
- **Structures, decorations and lakes,** every structure set the game knows, modded ones too, marked where the biome
  will not have it.
- **World options:** always day, always clear and whether mobs spawn as picture switches, saved with the preset;
  mods and packs add their own as data files
  ([world options](https://github.com/sparten11740/mc-flatgen/blob/main/docs/world-options.md)).
- **Presets:** save your own, use the game's and Flatgen's built-in ones, each a card of its layers in the sky; search
  them, star favourites, pick a default that is ready the moment you choose Superflat, share a preset as text and
  paste one back, drop preset files on the screen.
- **Templates:** a tall flat world, an airship field, a water world, the void with a platform or test layers from a
  few settings, with what each makes drawn beside them as you change them.
- **Works without reading:** every control has a picture, colour is never the only sign, the screens work with the
  keyboard alone, and the game's narrator reads them.
- **Ten languages:** English, German, Simplified Chinese, Japanese, Korean, Russian, Brazilian Portuguese, Spanish,
  French and Polish.
- **Mods' flat world types,** such as an airship-ready type, open Flatgen too.
- **For modpacks:** ship presets and a default
  ([pack authors](https://github.com/sparten11740/mc-flatgen/blob/main/docs/pack-authors.md)).
- **A flat Nether and End:** tabs above the column give the Nether and the End layers and a biome of their own;
  portals, the Nether's fortresses and bastions, the dragon and the way home work as always, and the world opens
  without Flatgen.
- **Exports:** a preset as the lines a server's `server.properties` needs, or as a datapack that adds it as a World
  Type, for worlds made without Flatgen.

Worlds made with Flatgen are plain superflat worlds: they open without the mod. Flatgen is a client mod: servers don't
need it, and on Fabric it needs no Fabric API.
