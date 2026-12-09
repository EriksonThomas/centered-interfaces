# Contributing

This repository contains only Centered Interfaces. Keep the existing
`rsabBankPosition` config group and bank mode/position keys so existing profiles
continue working. Each additional supported window has independent settings.

Support new windows explicitly with verified native layouts, title/control
bounds, and popup guards. Preserve native dimensions and clipping relationships.
Do not add arbitrary widget-ID positioning or combat-panel modifications.

Use JDK 17 and Java 11-compatible source. Prefer RuneLite's public API. Before
submitting changes, run `gradlew clean build`, inspect the diff, and document any
manual validation still needed. Keep generated JARs and account/profile data out
of Git. Preserve upstream copyright headers and packaged notices.

Automated tests run headlessly. Interface changes also need manual in-game checks
of positioning, click targets, popups, native resizing and restoration.

The project is licensed under BSD-2-Clause. Retain the project license and the
Improved Banking notices in source and packaged resources.
