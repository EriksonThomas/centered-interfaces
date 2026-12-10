<img src="icon.png" width="48" height="48" align="right" alt="Centered Interfaces icon">

# Centered Interfaces

Move or center native game windows while preserving their size.

Supported windows: **Bank**, **Bank PIN**, **Collection Log**, **Combat Tasks**, **Deposit boxes**,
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
- Bank PIN entry has its own position settings, separate from the bank window.
- Native skill-guide and Collection Log resizing remains available. Positioning
  pauses during the native move/resize gesture and resumes afterward.

Supports the **Resizable - Classic** and **Resizable - Modern** game client
layouts, including Stretched Mode. Fixed mode keeps its native placement.
The plugin yields when another active modal shares the window's
foreground container or when the window cannot fit its clipping area.

Improved Banking and Flexible Bank are declared conflicts.

## Screenshots

Grand Exchange and skill-guide windows before and after repositioning. The dark appearance comes from a separate resource pack; Centered Interfaces controls window placement.

### Grand Exchange

| Native position | With Centered Interfaces |
| --- | --- |
| <img src="screenshots/grand-exchange-native.png" width="480" alt="Grand Exchange in its native position"> | <img src="screenshots/grand-exchange-centered.png" width="480" alt="Grand Exchange repositioned with Centered Interfaces"> |

<br>

### Skill guide — portrait layout

| Native position | With Centered Interfaces |
| --- | --- |
| <img src="screenshots/skill-guide-native.png" width="360" alt="Skill guide — portrait layout in its native position"> | <img src="screenshots/skill-guide-centered.png" width="360" alt="Skill guide — portrait layout repositioned with Centered Interfaces"> |

<br>

## Known limitation

Some RuneLite overlays, such as the Fishing panel, and the anchor guides shown
while holding Alt can shift when a supported window opens, is centered, or is
Alt-dragged. They use the same positioning reference as the window's container.
The plugin moves that container without changing its size or scale; closing the
window restores its normal position. This affects both position modes and does
not change the other overlays' saved settings.

The game's optional native FPS/debug counter also moves with that container.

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

This plugin was written with the assistance of AI.

Licensed under the [BSD 2-Clause License](LICENSE).

Includes widget-positioning and drag-handling code adapted from
[Improved Banking](https://github.com/wukuna/improved-banking) by wukuna.
