# F35 The library's action buttons tidied

Milestone: after v1 · Release: v1.x · Status: todo · Depends on: F34

## Why

The owner called the library's row of actions (Copy, Share, Save over, Delete, Default, Use) slop (2026-12-06): each
button pads its picture and words its own way, Share shows two pictures (an arrow before the clipboard), Save over and
Default show item pictures (a book and quill, a bed) beside line icons, the pictures and words do not line up from one
button to the next, and the Default switch crowds its word. To be done once F34 is finished.

## Acceptance criteria

- [ ] Every action button has one picture, of the same kind (the line icons), at the same distance from its edge and
  from its word, and the words line up along one baseline.
- [ ] The buttons' paddings and gaps come from one place in the GUI toolkit, so a new action follows them.
- [ ] Default's switch sits in the button's own layout with the same gaps as a picture.
- [ ] Screenshots on 1.21.1 and 26.4, at GUI scales 2 and 4, show the row even.

## Design

## Tried

## Tests
