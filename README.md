# Bank Position

A standalone RuneLite plugin for moving or centering the bank while preserving
its native size.

## Features

- **Always centered** keeps the bank centered in the full game canvas, including
  portrait layouts, as the window changes size.
- Hold **Alt** and left-drag the bank title to move it. A completed drag selects
  **Alt-drag (saved)** and saves the position separately for each RuneLite profile.
- Select **Always centered** again to resume automatic centering.

Supports the **Resizable - Classic** and **Resizable - Modern** game client
layouts, including Stretched Mode. Fixed mode keeps its native placement.
The plugin yields when another active modal shares the bank's
foreground container or when the bank cannot fit its clipping area. The game's
optional native FPS/debug counter shares that container and moves with it while
banking; RuneLite's separate FPS overlay is unaffected.

Improved Banking and Flexible Bank are declared conflicts.

## Build

Use JDK 17 with the checked-in Gradle 8.8 wrapper. Code targets Java 11 and the
current development pin is RuneLite 1.13.9.

```powershell
.\gradlew.bat clean build
```

The standalone artifact is `build/libs/bank-position-0.1.0-SNAPSHOT.jar`.
On Linux/macOS use `./gradlew`. After dependencies have been cached, add `--offline`.
Tests are headless and do not launch RuneLite.

## Credits

Includes widget-positioning and drag-handling code adapted from
[Improved Banking](https://github.com/wukuna/improved-banking) by wukuna.
