# F36 Create the world from the editor

Milestone: after v1 · Release: v1.x · Status: done · Depends on: F34

## Why

The owner asked to start the game straight from Flatgen's editor (2026-12-06), rather than pressing Done and then the
game's Create New World.

## Acceptance criteria

- [x] A Create world button right of Done applies the preset as Done does and creates the world.
- [x] With stated layers it creates the world once the game has taken Flatgen's data pack; if the game refuses the
  pack, the Create World screen shows instead.
- [x] Tests and play tests on every node.

## Design

- Create world presses the Create World screen's own `onCreate` (widened), so the game's questions still come.
- `StatedWorlds.apply` takes what to do once the world keeps the preset, and drops it if the game refuses the pack.

## Tried

## Tests

Played 2026-12-06 on Forge 1.20.1, Fabric 1.21.11 and NeoForge 26.3 with a stated preset: Create world, the game's
experimental question, the world; it opens on a vanilla server without Flatgen with every stated row.
