# F35 The library's action buttons tidied

Milestone: after v1 · Release: v1.x · Status: doing · Depends on: F34

## Why

The owner called the library's row of actions (Copy, Share, Save over, Delete, Default, Use) slop (2026-12-06): each
button pads its picture and words its own way, Share shows two pictures (an arrow before the clipboard), Save over and
Default show item pictures (a book and quill, a bed) beside line icons, the pictures and words do not line up from one
button to the next, and the Default switch crowds its word. To be done once F34 is finished.

## Acceptance criteria

- [x] Every action button has one picture, of the same kind (the line icons), at the same distance from its edge and
  from its word, and the words line up along one baseline.
- [x] The buttons' paddings and gaps come from one place in the GUI toolkit, so a new action follows them.
- [x] Default's switch sits in the button's own layout with the same gaps as a picture.
- [x] Screenshots on 1.21.1 and 26.4, at GUI scales 2 and 4, show the row even.

## Design

- Buttons lay out their picture's visible part and their words through `ButtonLayout`, with the same inset before the
  picture and after the words, and are as wide as that needs; a switch takes the place after the words.
- Line icons are drawn on a 24-unit square, their ink inside a 2-unit margin and reaching at least 14 units
  (`IconSpritesTest`), at 8 GUI px, about as tall as the text's capitals.
- Text is placed by the middle of its capitals and pictures by their own middle, both on the row's middle
  (`TextStyleTest`).
- A command's button shows one line icon; item pictures stand for things (presets, blocks, options), not commands. The
  library's actions take line icon names only.

## Tried

## Tests
