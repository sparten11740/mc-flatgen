# F33 NeoForge on 1.21

Milestone: after v1 · Release: 1.2.0 · Status: done · Depends on: F20

## Why

NeoForge players still on Minecraft 1.21, which 1.21.1 only patched, can use Flatgen.

## Acceptance criteria

- [x] The 1.21.1 NeoForge jar loads on 1.21 with NeoForge 21.0, rather than a jar of its own.
- [x] The boot test boots it on a 1.21 server; CurseForge lists it for 1.21 and 1.21.1.

## Design

- The jar accepts Minecraft 1.21 and 1.21.1 and NeoForge from 21.0.143, the first stable release for 1.21 (21.0 is
  1.21's line, 21.1 1.21.1's), as the 1.20.1 Forge jar accepts NeoForge 47.1 and the 26.1 Fabric jar every 26.1
  release. `tools/boot.mjs` already boots each jar on the oldest loader its metadata accepts, so it now boots this one
  on a 1.21 server.
- Fabric stays on 1.21.1.

## Tried

- The 260 game and NeoForge members the jar calls, with the classes they resolve through, are the same in NeoForge
  21.0.143 (1.21) as in 21.1.248 (1.21.1), and so are the mixin's targets in `WorldCreationUiState`; the calls into FML
  compile against 21.0.143's.
- Built against Minecraft 1.21 and NeoForge 21.0.143 unchanged, the node passed its unit tests and 26 GameTests.
- Not tried: a 1.21 client with the jar; Blockpilot has no 1.21 release to drive one.

## Tests

- `tools/boot.mjs` boots the jar on NeoForge 21.1.248 and 21.0.143.
