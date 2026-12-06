# F34 Block states on layers

Milestone: after v1 · Release: v1.x · Status: doing · Depends on: F21, F22

## Why

Builders asked for layers that keep a block's properties (a CurseForge request: tall grass with its top half, stairs
facing a way, waterlogged blocks): meadows of two-block plants, deep snow, waterlogged floors, logs lying down, ripe
crops. The game's superflat settings keep only a block per layer, always in its default state.

## Acceptance criteria

- [ ] A layer may carry a block state, the properties the player set; files keep it, and every edit that keeps a layer
  keeps its state.
- [ ] A world created from a preset with stated layers generates them with their states, and still opens without
  Flatgen; a preset without states creates exactly the world it did before.
- [ ] The editor shows a layer's state and lets the player change it; the column draws it.
- [ ] Copying and pasting a code keeps states; a code without them stays the game's.
- [ ] Missing properties are found and offered like missing blocks; exports say what they cannot carry.
- [ ] `docs/pack-authors.md` describes a layer's `properties` for presets in packs.
- [ ] Tests and play tests on every node.

## Design

Decided with the owner (2026-12-06) and by a panel of a user-experience expert, a builder and an engineer while the
owner was away.

- **Model.** `Layer` gains `state`, the properties the player set by name, sorted and immutable; a plain layer has none.
  Preset files write it as the layer's `properties` object, as the game's block-state JSON names them, and write format
  2 only when some layer has one, so an older Flatgen warns exactly about the files it would damage by saving them.
  Edits that keep a layer keep its state; picking another block keeps the properties the new block has with a value it
  allows (`SetBlock`, given the new block's properties by the picker).
- **Generation.** The game's `FlatLayerInfo` keeps a block, never a state, so a world keeps states in a data pack of its
  own, made only when a dimension has a stated layer:
  - Each block row of a stated layer is `minecraft:cave_air` in the game's settings, and the settings' features switch
    is on. Cave air, not air: the game takes an all-air stack for the void and drops its features, and it marks the
    rows for reading back. The game's settings JSON itself (`VanillaSettings`) keeps blocks as they are by default;
    the cave-air stand-ins are a step of their own before it, taken for the world at Done, the game's editor and the
    datapack export, not for server lines.
  - The pack adds a copy of the dimension's biome under Flatgen's id, `flatgen:<dimension>/<namespace>/<path>` (the
    panel's choice over replacing the biome under its own id, which would also change real dimensions using that biome,
    such as the End's pillars for a flat overworld on `the_end`, would collide between dimensions, and would lose the
    biome's own features on a second Done). The copy is the game's own codec output of the biome, in every tag the
    biome is in, with one `fill_layer` feature per stated row in the first decoration step and the biome's own features
    only when Decorations is on. Superflat copies a biome's features but never its carvers, and `fill_layer` fills only
    air, which cave air is.
  - The pack goes into the Create World screen's temporary data-pack folder, named with a hash of its contents so a
    change reloads, and vanilla's own reload brings it in, the same one the Data Packs button runs; the game copies it
    into the new world. The screen keeps that folder, its pack repository (which loaders fill with mods' data packs)
    and the reload private, so access wideners (Fabric) and transformers (NeoForge, Forge) open them: the owner chose
    this over reimplementing the reload, as an exception to decision 2.3 that changes nothing on the screen.
  - Done applies everything first, then reloads; the game shows its own working screen and returns to the Create
    World screen. Reopening the editor reads the states back from the reloaded registry's copy biomes, the truth of what
    will generate, so it follows what the player does on the Data Packs screen; it maps a copy back to the biome it
    copies, and the features switch that stated rows turn on back to the player's Decorations.
- **Editor.** A chip on the layer card shows the state in words and opens a popover with each property's values as
  pictures; the block tile and the column draw the block in its state. Offered by property name, so modded blocks
  reusing them work: facing, axis, half, type, waterlogged, layers, age, rotation, bites, candles, pickles; the rest
  only in Advanced, under their own names. Leaves are kept from decaying. Picking a two-block plant makes the layer its
  lower half and adds its upper half above.
- **Codes.** A stated layer is written as `block[property=value,…]`, the syntax of the game's commands, which Flatgen's
  paste reads; a code without states stays exactly the game's.
- **Done.** While a layer has a state, a notice by Done says the world gets a data pack, so the game asks about
  experimental settings on creating and opening it, and the biome gets Flatgen's id.
- **Game's editor.** With states, Flatgen asks first: the game's editor shows those rows as cave air.
- **Exports.** The datapack export carries the copy biomes; server lines cannot, so they give the blocks as they are by
  default and say so.
- **Known limits.** Structures take the ground's height without stated rows on top, so a village may stand a stated
  top layer deep in it. Mods that add features to biomes by tag (NeoForge's biome modifiers, Fabric's biome
  modifications) add them to a copy too, even with Decorations off.

## Tried

## Tests
