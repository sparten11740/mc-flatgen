# Flatgen plan

Flatgen replaces Minecraft's superflat customisation screen (Create World → World → World Type: Superflat → Customize)
with a preset editor: a layer column edited directly, block and biome pickers with pictures, facts about the world
before it is created, presets with favourites and a default, and templates that generate presets from a few sliders.
The work itself is in `docs/backlog/`, one file per feature; this file is what holds across features.

## 1. Goals

1. **Show what the world will be like** before it is created: weather at the surface, slimes, hostile mobs, height.
2. **Know the modpack:** every block, biome and structure set comes from the game's registries, grouped by mod.
3. **Remember how the player likes it:** presets, favourites, a default applied on choosing Superflat, recents.
4. **Very good usability:** edit layers where they are drawn, undo everything, keyboard throughout.
5. **Usable without reading:** a picture for every control and fact.
6. **Worlds stay vanilla:** Flatgen only ever produces Minecraft's own flat generator settings and game rules, and for
   layers with block states a data pack inside the world (F34), so a world opens without Flatgen.
7. **Many versions from one tree:** v1 1.21.1 (NeoForge, Fabric), v2 26.1 (NeoForge, Fabric), then 1.20.1 (Forge,
   Fabric) and 1.21.11, 26.2, 26.3 (NeoForge, Fabric), as Blockpilot builds them, and v5 26.4 (NeoForge, Fabric).

Not goals: several biomes in one flat world (needs a generator of Flatgen's own, breaking goal 6); editing the
Default, Amplified or other noise world types.

## 2. Decisions

1. **Own mod, not a fork of FlatEdit+.** FlatEdit+ on 1.21.1 is its oldest build, lacks favourites, defaults, biome
   facts and modded structures, needs BoxLib and is GPL-3.0; Flatgen is Apache-2.0 OR MIT like the owner's other mods.
2. **The Customize button is the only way in.** One mixin every loader shares, at the return of
   `WorldCreationUiState#getPresetEditor`, hands the game Flatgen's editor for Superflat and for mods' world types
   that are superflat underneath (F18); it took the place of NeoForge's `RegisterPresetEditorsEvent`, which registers
   editors by world type before the world types mods add are known.
3. **The Create World screen and its World tab are never changed.** Create Aeronautics hooks into the World tab's
   constructor and into world creation; replacing or re-laying out either would break it. Flatgen only adds listeners
   through public methods (F12) and its own screens. The one exception (F34): access wideners and transformers open
   the screen's private data-pack folder, pack repository and reload, so a world's data pack comes in the way the Data
   Packs button brings one; nothing on the screen changes.
4. **Client mod.** Flatgen works on the client only and servers never need it, yet both jars load harmlessly on one,
   so a modpack can ship them everywhere: Fabric's entrypoint and mixin are client-only, NeoForge builds the mod on the
   client only, Forge (1.20.1) builds it everywhere but wires it only on a client, and neither side asks the other for
   it when connecting. The one server-side step, setting the clock on
   a new world's first start for "always day" (F10), runs on the integrated server inside the client.
5. **GUI behind a toolkit of Flatgen's own** (3.3), as the game's GUI drawing changed in 1.21.6 and 26.1 and its input
   events in 1.21.9.
6. **Java 17 in all shared code** from the start, as the 1.20.1 nodes compile it.
7. **Presets are files, choices are separate.** Each preset is a JSON file in `config/flatgen/presets/`; favourites,
   the default and recents are in `config/flatgen/library.json`, so preset files can be shared as they are.
8. **World options are data other mods can add** (F27). A switch in the editor that does something to the world (a
   game rule, structures, a template placed at spawn on the first start) is a JSON file in a mod's or pack's
   resources; Flatgen's own switches are written the same way. A Java API (F28) follows only once a mod needs code.
   Worlds still open without Flatgen, as every effect leaves vanilla settings or blocks behind.

## 3. Architecture

### 3.1 Packages and dependency direction

Everything is under `dev.flatgen`. Each feature has its own package (`config`, `editor`, `preset`, `layers`, `blocks`,
`biomes`, `facts`, `structures`, `options`, `library`, `templates`, `exports`, `dimensions`, `states`), and logic
several features share has one of its own (`search` for the pickers' search, `json` for reading Flatgen's files, `packs`
for the files of the data packs it writes, `pictures` for the pictures its rules name and how a block's model faces lie
in a picture of the block), split the same way in each:

| Part | Holds | May depend on |
|---|---|---|
| `<feature>/rules/` | The feature's logic as plain Java: records, pure functions, edits. Same on every version. | Other features' `rules`, the JDK, Gson. Never Minecraft, never a loader. |
| `<feature>/` | Game-facing code that is the same on every version. | Its `rules`, other features' public types, `mc/`, Minecraft classes that do not change between the versions built. |
| `<feature>/client/` | The feature's widgets and screens. | Its feature, other features' public types, `client/gui/`, `mc/`. |
| `client/gui/` | Flatgen's GUI toolkit (3.3). | Itself, `mc/` for drawing and input, `rules`, the root. |
| `client/LoaderEvents` | The loader events Flatgen answers, which the platform halves forward and it hands to the features they concern. | Features and their client code. Only the platform halves depend on it. |
| `mc/` | The game's API that may differ between versions, behind Flatgen's own names (3.2). | `rules` types, the root, Minecraft. Never a feature's game-facing or client code. |
| `dev.flatgen` itself | `Flatgen`: what the whole mod names alike, such as its mod id. | Nothing of Flatgen's. Anything may depend on it but `rules`. |
| `compat/<mod>/` | Optional integrations with other mods (Blockpilot's commands, F26), loaded only when the mod is there. | Anything but the platform halves. Only the platform halves depend on it. |
| `platform/` | `ClientPlatform`, the interface shared code reaches loader hooks through, and its holder. | Nothing loader-specific. |
| `platform/<loader>/` | Entry points, event wiring that forwards each event to `client/LoaderEvents`, the mixins only one loader needs (both loaders' one mixin, F18, is the editor's: `editor/client/mixin`). | Anything. Nothing depends on it. |

The direction is always towards `rules`: platform → client → feature → `mc` → rules. A test reads the sources, imports
and fully qualified names alike, and fails on a reference against this table (F00).

### 3.2 Versions and loaders

- Stonecutter, set up as in Blockpilot: each node is `<minecraft>-<loader>`, built by `build.<loader>.gradle.kts`, with
  its versions in `flatgen/versions/<node>/gradle.properties`. The checked-in node is `1.21.1-neoforge`.
- `src/main` is shared by every node. `src/<range>` (first `src/1.20.1`) is a version tree, serving its version up to
  the next tree's, for the classes that differ between versions. A class lives in `src/main` until a version built
  needs it to differ; then it moves into the trees, one copy per range, as each node reads one tree only. So that such
  a move stays small, the game's API that may change (world creation, drawing, input) is called from `mc/` and the
  GUI toolkit's base classes (3.3), not from features. Tree classes sit in the package they belong to and keep its
  dependency rules.
- A plain rename between versions is a rename rule in `stonecutter.gradle.kts`, naming the release that introduced it;
  a small difference is a `//? if` block; anything larger is a tree class. Resources whose format differs by release
  are kept once, in the latest format, and the build adapts them for a node from its properties: 1.20.1's data packs
  read structures from `structures/`, and its TrueType fonts need other sizes and shifts to look as they do later.
- The GameTests (`src/gametest`) have no version trees: their loaders' glue, a whole different registration from 1.21.5
  on, is a `//? if` block as Glowline's is, the one place a difference that large is not a tree class.
- Loader code lives in `platform/<loader>/`; each loader's build excludes the others' folders. Shared code names no
  loader; `//? if neoforge` and friends appear only in build-adjacent code where a tree class would be heavier.
- Each loader opens the game's private members its own way from one list (F34): Fabric's access widener, in the game's
  own names. The NeoForge build turns it into an access transformer; Forge 1.20.1's, in the game's intermediate names,
  is kept by hand, each line naming the widener's member, which a test compares. `common.gradle.kts` leaves the widener
  and Fabric's mixins out of the other loaders' jars and puts their transformer in META-INF.

### 3.3 GUI toolkit

Flatgen's screens are built from widgets of its own (`client/gui/Widget`) that draw through `client/gui/Canvas` (fill,
outline, text, a button's face, a field's box, a block's side, clipping, tooltips) and hear the mouse through the
widget's own methods; `WidgetGroup` hands input to a screen's widgets or to a part of a screen, as `ScrollGroup` does.
`FlatgenScreen`, the base of every Flatgen screen, turns plain calls into widget calls, the keyboard's focus (F16)
included, and hands widgets' `Narration` to the game's narrator, which only `Narration` itself writes to. The game
reaches it through `GameScreen`, the one class extending Minecraft's `Screen`, one per version tree (3.2), as the game's
screens take different callbacks in each (26.1 passes input events and extracts what to draw). Everything is drawn
through `McCanvas`, which implements `Canvas` over the game's GUI graphics, and `mc/BlockSides`; both stay in
`src/main`, the drawing calls that only changed names as rename rules and the few that work otherwise as `//? if`
blocks, and the block models they read come from `mc/BlockModels` in each tree. Features' widgets therefore compile
unchanged on every version.

Shared widgets used by several features live once in `client/gui/`: `PickerScreen` and its `CardGrid` (the block and
biome pickers, both `ShelvedPickerScreen`s with shelves of kinds down their side; the grid also the preset library),
`Toggle` (world options, structures, templates), `PictureButton`, `PictureTab` (the editor's dimensions), `Badge`
(facts), `Slider` (templates), `Stepper` (a number's step down and up in one box, as a layer's thickness and the
templates' settings), `GhostRow` (a row not there yet, as the cards' New layer), `PanelScreen`, a raised panel over a
screen, and on it `MenuScreen` with its `MenuItem` (a menu under a button, as the library's) and `DialogScreen` (a
dialog in the middle, as a layer's state, with its `PictureChoice`s), `StateChip` (how a thing stands, opening what
changes it, as a layer's state), `Notice` (a short notice that says more in its tooltip), `ChoiceCard` (one of a few
choices with a picture and a line on it, as the templates), `QuestionScreen` (asking before what cannot be undone),
`Icon` with Flatgen's own pictures (`tools/sprites.py`) and the look's line drawings, `Label`, `Caption`, `Chip`,
`Surface`, `TextField`, `TextLines`; every button lays its picture and words out through `rules/ButtonLayout`; `Control`
is what the keyboard's focus moves to, `Keys` the keys controls answer alike. Flatgen's screens count in GUI pixels of
their own (`rules/LayoutScale`) and draw in one look: the colours and sprites of `Look`, the fonts of `TextStyle`, all
written by `tools/modern_look.py` (docs/design/simple-editor.md). The sprites are the game's GUI sprites; 1.20.1, which
has none, and 1.21.1 draw them through `GuiSprites` in their trees, cut in nine and stretched, as 1.21.1's own drawing
tiles their edges and middles one draw call each, thousands a frame for a sheet, until 1.21.11 batches them and
stretches the middle (`stretch_inner`); and its fonts are rewritten by the build (3.2).

### 3.4 Extension points

Things that grow are lists of small classes behind an interface, so adding one never edits the others:

- `editor/client/panel/EditorPanel`: the editor screen's panels (layers, blocks, history, code; later biome,
  structures, world settings), each in its feature's `client` package, listed in `editor/client/EditorPanels`. A panel
  places its widgets in the editor's regions (`EditorRegion`: header, the bar above the layers, the layers, the world,
  the aside, the footer) through `EditorLayout`, reads and changes the editor through `EditorContext`, shows more while
  the editor is in Advanced, and may take keys of its own.
- `library/PresetSource`: where presets come from (the player's folder, built-ins, pack resources).
- `templates/rules/Template`: each template.
- `options/rules/Effect`: each kind of world option effect (F27); the options themselves are data files that mods and
  packs add.
- `facts/rules/Fact`: each world fact.
- `editor/client/PresetEditors`: which world types Flatgen edits (a key, or a test on the world type from F18).

### 3.5 Storage

- Each feature that keeps a player's choices owns one file named after it, so a feature's data never grows another's
  class: `config/flatgen/flatgen.json` (the `config` feature: whether Flatgen is on, and whether the editor opens in
  Advanced), `library.json` (F12: favourites, the default, recents, start on Superflat, which built-ins show),
  `blocks.json` and `biomes.json` (F05, F07: recent and starred).
- `config/flatgen/presets/*.json`: one preset per file, format of F02, written atomically.
- `config/flatgen/exports/`: datapacks exported by F21.

## 4. Testing

- **Unit tests** for every `rules` package: no game, fast, on every node's build.
- **GameTests** for what needs the game: settings conversions, generation of a preset's chunks, facts against the
  game's own rules. NeoForge and Forge run them in `runGameTestServer`, Fabric in `runGameTest`.
- **Play tests** in a dev client with Blockpilot (its safety level at `all`, which lets it drive the Create World
  screen): open Customize, edit, apply, create the world, check it; screenshots of every screen.
- **Boot test** of each jar as players run it, before a release (F20).
- **The architecture test** of 3.1 and the translation key test of F19.

## 5. Working rules

The tests check the rules the code keeps (`BoundariesTest`, `CodeStyleTest`); the git hooks in `.githooks` check
commit subjects and build every node before a push (`GitHooksTest`).
