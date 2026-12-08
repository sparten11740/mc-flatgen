# F37 Layers the game undoes

Milestone: after v1 · Release: v1.x · Status: done · Depends on: F34

## Why

Superflat writes layers without block updates, so snow on stairs pops off in a wave and corner stairs straighten once
a block next to them changes (owner, 2026-12-06). The owner chose a warning on the card and in the dialog (canvas A, C).

## Acceptance criteria

- [x] A layer that won't hold wears an amber sign beside its chip; its tooltip says what happens and why.
- [x] In the state dialog, values that won't hold, or undo the layer above or below, carry an amber dot, and a line
  under the row says why.
- [x] Works for modded blocks: the game's own blocks are asked.
- [x] Tests and play tests on every node.

## Design

- `BlockUpdates` asks each block `canSurvive` and `updateShape` from every side in a column of the layers, through a
  level that holds only that column; a block that can't be asked counts as holding.
- A change counts in a property the editor offers or the player set, so fences joining up are no warning; a block
  turned into another, as kelp into its stem, holds.

## Tried

## Tests

Played 2026-12-06 on Forge 1.20.1, NeoForge 1.21.1 and NeoForge 26.3: the sign on snow over stairs and on corner stairs,
and their shapes' dots; on NeoForge 1.21.1 also the stairs' bottom half dotted for the snow above. GameTests on every
node.
