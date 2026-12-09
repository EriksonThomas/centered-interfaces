# Bank Position

A standalone RuneLite plugin for moving or centering the bank while preserving
its native size. This project is being prepared for Plugin Hub submission; it
has not been approved or listed there.

## Features

- **Always centered** keeps the bank centered in the full game canvas, including
  portrait layouts, as the window changes size.
- Hold **Alt** and left-drag the bank title to move it. A completed drag selects
  **Alt-drag (saved)** and saves the position separately for each RuneLite profile.
- Select **Always centered** again to resume automatic centering.
- Native bank dimensions and item/button hitboxes remain under game control.

Works in both resizable game modes and with Stretched Mode. Fixed mode keeps its
native placement. The plugin yields when another active modal shares the bank's
foreground container or when the bank cannot fit its clipping area. The game's
optional native FPS/debug counter shares that container and moves with it while
banking; RuneLite's separate FPS overlay is unaffected.

Use only one bank-position plugin at a time. Improved Banking and Flexible Bank
are declared conflicts. Normal clicks, item drags and the close/settings buttons
remain ordinary game interactions. There are no automatic game actions.

## Build

Use JDK 17 with the checked-in Gradle 8.8 wrapper. Code targets Java 11 and the
current development pin is RuneLite 1.13.9.

```powershell
.\gradlew.bat clean build
```

The standalone artifact is `build/libs/bank-position-0.1.0-SNAPSHOT.jar`.
On Linux/macOS use `./gradlew`. After dependencies have been cached, add `--offline`.
Tests are headless and do not launch RuneLite.

For the owner's manual testing only, `gradlew run` starts RuneLite with this one
plugin. The RSAB launcher repository loads this project alongside the owner's
other independent plugins. Existing settings remain in `rsabBankPosition`.

## Manual validation still required

Check landscape/portrait, both resizable modes, Stretched Mode, window resizing,
bank height stability and actual item/button hitboxes. Check Alt-drag from both
modes, cancellation, focus loss, closing the bank during a drag, profile switching,
logout/login and disabling while the bank is open. Confirm saved positions remain
independent and that the native placement returns when disabled.

## Source and attribution

Extracted from the owner's custom plugin bundle without unrelated plugins,
account data, client binaries, or the old launcher's Git history.
Bank positioning references [Improved Banking](https://github.com/wukuna/improved-banking)
at `78c78d0a1c7680dd8873c26ef93ac64174a97b01`. Its BSD 2-Clause notices are
retained in source and `src/main/resources/META-INF/licenses` and included in the
JAR, including when RuneLite uses its standard build.

This extraction does not introduce a project-wide license for the owner's
additions. An explicit license and final submission checks remain separate work.
