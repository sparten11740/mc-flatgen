# F34 Block states on layers

Milestone: after v1 · Release: v1.x · Status: done · Depends on: F21, F22

## Why

Builders asked for layers that keep a block's properties (a CurseForge request: tall grass with its top half, stairs
facing a way, waterlogged blocks): meadows of two-block plants, deep snow, waterlogged floors, logs lying down, ripe
crops. The game's superflat settings keep only a block per layer, always in its default state.

## Acceptance criteria

- [x] A layer may carry a block state, the properties the player set; files keep it, and every edit that keeps a layer
  keeps its state.
- [x] A world created from a preset with stated layers generates them with their states, and still opens without
  Flatgen; a preset without states creates exactly the world it did before.
- [x] The editor shows a layer's state and lets the player change it; the column draws it.
- [x] Copying and pasting a code keeps states; a code without them stays the game's.
- [x] Missing properties are found and offered like missing blocks; exports say what they cannot carry.
- [x] `docs/pack-authors.md` describes a layer's `properties` for presets in packs.
- [x] Tests and play tests on every node.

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
  - Done applies the preset with its blocks as they are by default first, so the world stays whole should the game
    refuse the pack, then reloads; the game shows its own working screen and returns to the Create World screen, where
    the preset applies as the world keeps it once the pack is in. A Done that changes no state keeps the pack and
    reloads nothing. Should the game refuse the pack, Flatgen takes it out of the folder and shows the screen again.
  - Reopening the editor reads the states back from the reloaded registry's copy biomes, the truth of what will
    generate; it maps a copy back to the biome it copies, and the features switch that stated rows turn on back to the
    player's Decorations.
  - The pack follows the screen: leaving a world type Flatgen edits takes it out, and should the Data Packs screen take
    it out, the preset applies again with its blocks as they are by default, on its own biome and Decorations, as a
    biome copy the game no longer has would turn into plains. A screen re-creating a world with stated layers is
    followed the same way.
- **Editor.** A chip on the layer card, right of its name beside the depth stepper and as tall as it, shows the state, a
  picture and a word for each property, and opens a dialog with each property's values as pictures (as words where they
  look the same); the block tile and the column draw the block in its state, water the game's own texture in the biome's
  colour behind the block, so it shows where the block leaves room. Every block with a property offered gets the chip:
  grey with its current values while the block sits as it comes, blue with what differs once set; a block without one
  gets none. The owner chose this (2026-12-06, on a design canvas) over the card opening in place and over picking the
  state in the block picker, and the grey chip over a dashed one without values and over one shown only on hover.
  Offered by property name, so modded blocks reusing them work: facing, axis, half, type, waterlogged, layers, age,
  rotation, bites, candles, pickles; the rest only in Advanced, under their own names. Leaves stay as the game has them,
  decaying unless the player sets `persistent` in Advanced: kept from decaying by Flatgen, every leaves layer would need
  the data pack and its question (the owner's choice, 2026-12-06). Picking a two-block plant makes the layer its lower
  half and adds its upper half above; its Half row switches either.
- **Codes.** A stated layer is written as `block[property=value,…]`, the syntax of the game's commands, which Flatgen's
  paste reads; a code without states stays exactly the game's.
- **Done.** While a layer has a state, a "Data pack" notice after undo and redo says, in its tooltip: "Advanced layer
  settings require a small data pack. Expect the game to ask about experimental settings."
- **Game's editor.** With states, Advanced's Game's editor button asks first, "Open the game's editor?": "You're using
  advanced block states. Editing and saving your preset in the game's editor will undo those changes." (Open it anyway,
  Stay in Flatgen). The game's editor shows those rows' blocks as they come, and its Done gives the world layers without
  states, so Flatgen then takes the pack out, as leaving Superflat does, or keeps only its overrides of other packs'
  dimensions (F22); its Cancel changes nothing, and saved presets keep their states.
- **Exports.** The datapack export carries the copy biomes; server lines cannot, so they give the blocks as they are by
  default and say so.
- **Known limits.** Structures take the ground's height without stated rows on top, so a village may stand a stated
  top layer deep in it. Mods that add features to biomes by tag (NeoForge's biome modifiers, Fabric's biome
  modifications) add them to a copy too, even with Decorations off. Turning Flatgen's pack back on on the Data Packs
  screen does not bring the states back; Done in the editor does. After a reload the Create World screen opens on its
  Game tab, as the game rebuilds it.

## Tried

- 2026-12-06, 1.21.1 NeoForge from the branch, Blockpilot 1.6.0-alpha.1, a default preset of bedrock, a waterlogged
  top oak slab and two rows of snow eight layers deep:
  - Choosing Superflat applied it with a reload; the world had each row in its state, and the pack in its `datapacks`.
  - The editor, opened through Customize, read back snow, oak slab and bedrock on plains, not cave air; its unchanged
    Done went straight back to Create World.
  - A second Create World left for Large Biomes made a world with no Flatgen pack and no experimental-settings warning.
  - `flatgen:open` shows the editor at once, before the default preset's reload ends and shows Create World over it;
    a player cannot press Customize during the game's working screen, so play tests go through Customize.
- 2026-12-06, the same world opened on a vanilla 1.21.1 server without Flatgen: the pack was on from the world, the copy
  biome was found, and a chunk the server generated itself, at 2000, 2000, had every row in its state.
- 2026-12-06, 1.21.1 NeoForge, a default preset on snowy plains:
  - Taking the pack out on the Data Packs screen applied the preset again on snowy plains, its blocks as they come.
  - Re-Create of a world with stated layers read them back; taking its pack out did the same, where it first failed
    the game's reload (Flatgen applied inside the screen's listeners), and the new world had snowy plains, the blocks
    as they come, no pack folder and no experimental-settings question.

## Tests

Played 2026-12-06 on Forge 1.20.1, Fabric 1.21.11 and NeoForge 26.3: a pasted stated code, a world from a stated
preset, and its datapack export; the world, and a world made from the export, open on a vanilla server without
Flatgen with every stated row, at the spawn and on new ground (one block at 1.20.1's export lay under a village).
