# All-in-One (Android)

Kotlin + Jetpack Compose utility toolkit scaffolded for the imported repository `benedictromanov-crypto/All-in-one`.

> **Import Note:** The original repository only contained a placeholder `README.md` (`# All-in-one`) with no source code, schemas, or APIs to migrate. This project provides a complete, working Android starter app ready to use or extend with your source code and specifications.

## Included Utilities
- **Hub**: Asymmetric Bento dashboard with live status badges, spotlight cards, and customizable appearance.
- **Calculator**: Live recursive-descent expression parser (`+ − × ÷ ( ) % .`), error shake feedback, copy action, and session tape history.
- **Unit Converter**: Instant conversion across Length, Mass, Temperature, Volume, Data, and Speed with animated swap, precision controls, and full equivalents table.
- **Timer & Stopwatch**: Monotonic coroutine countdown timer with radial brass/cobalt dial & presets, plus stopwatch with fastest/slowest lap splits.
- **Tools (Scratchpad & Generators)**: Temporary session text buffer with stats & transforms (`UPPER`, `lower`, `Title`, `Trim`, `Sort`, `Dedupe`), `SecureRandom` password generator with strength meter, dice/coin rollers, and random range picker.

## Design & Motion Craft
Translated into native Jetpack Compose from the requested references:
- **taste-skill**: Restrained Obsidian/Alabaster studio palette, hairline glass edge refraction, asymmetric Bento hierarchy, `Space Grotesk` + `Plus Jakarta Sans` + `JetBrains Mono` typography.
- **transitions.dev**: Centralized `MotionTokens` (calibrated easing curves & springs), numeric rolling swaps, card resize springs, error shake, and system reduced-motion guard.
- **react-bits**: Native Compose `SpotlightBentoCard`, `ShinyText`, animated `BorderBeam`, `StaggeredEntrance`, and architectural `StudioDotBackground`.

## Tech Stack
- Kotlin, Jetpack Compose, Material 3, Navigation Compose
- DataStore Preferences (theme mode, haptics toggle, default converter category)
- Coil 2 (async local banner artwork)
- Gradle Kotlin DSL, AGP 9.1.1, compileSdk/targetSdk 36, minSdk 26