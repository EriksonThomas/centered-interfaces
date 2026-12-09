# Centered Interfaces

Move or center native game windows while preserving their size.

Supported windows: **Bank**, **Collection Log**, **Combat Tasks**, **Deposit boxes**,
**Grand Exchange**, **All Settings**, **Shops**, **Skill guides**, and **Slayer Rewards**.

## Features

- **Always centered** keeps each supported window centered in the full game canvas, including
  portrait layouts, as the window changes size.
- Hold **Alt** and left-drag a window's title to move it. A completed drag selects
  **Alt-drag (saved)** for that window.
- Each window has its own enable switch, position mode, and saved position in
  each RuneLite profile. Settings sections are listed alphabetically.
- Select **Always centered** again to resume automatic centering.
- Skill guides share one position across skills; shops and deposit boxes each
  share a position across their locations.
- Grand Exchange offers and trade history share the same position settings.
- Native skill-guide and Collection Log resizing remains available. Positioning
  pauses during the native move/resize gesture and resumes afterward.

Supports the **Resizable - Classic** and **Resizable - Modern** game client
layouts, including Stretched Mode. Fixed mode keeps its native placement.
The plugin yields when another active modal shares the window's
foreground container or when the window cannot fit its clipping area. The game's
optional native FPS/debug counter shares that container and moves with it while
a supported window is open; RuneLite's separate FPS overlay is unaffected.

Improved Banking and Flexible Bank are declared conflicts.

## Build

Use JDK 17 with the checked-in Gradle 8.8 wrapper. Code targets Java 11 and the
current development pin is RuneLite 1.13.9.

```powershell
.\gradlew.bat clean build
```

The standalone artifact is `build/libs/centered-interfaces-0.1.0-SNAPSHOT.jar`.
On Linux/macOS use `./gradlew`. After dependencies have been cached, add `--offline`.
Tests are headless and do not launch RuneLite.

## Credits

Includes widget-positioning and drag-handling code adapted from
[Improved Banking](https://github.com/wukuna/improved-banking) by wukuna.
