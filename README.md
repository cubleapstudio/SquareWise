# SquareWise — Chess Laboratory

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Android CI](https://github.com/cubleapstudio/SquareWise/actions/workflows/ci.yml/badge.svg)](https://github.com/cubleapstudio/SquareWise/actions/workflows/ci.yml)

**SquareWise** is an open-source Android chess laboratory by **[Cub Leap Studio](https://github.com/cubleapstudio)**, built for deliberate practice, guided analysis, and progressively harder positions.

## Features

- **Learning Path**: Structured lessons covering rules, tactics, calculation, spaced repetition, and practical endgames.
- **Practice vs. Engine**: Configurable opponents with adjustable target ELO (`200–2200`), search depth, error rate, style, and handicaps.
- **Player Rating**: Automatic ELO rating calculation and rated match history across engine games.
- **Play a Match**: Over-the-board pass-and-play with move safety, undo, hints, and promotion handling.
- **Review Decisions**: Post-game turning-point summaries, PGN import/export, and saved game history.
- **Offline-First**: Local Room & DataStore persistence with no account, permissions, or telemetry required.

## Architecture

- `:core:engine`: Pure Kotlin chess rules, FEN/PGN codecs, ELO calculator, curriculum, coaching, analysis, and AI.
- `:core:data`: DataStore settings, Room progress/history, and repository abstractions.
- `:app`: Jetpack Compose UI, Navigation 3, audio, animations, and responsive Material 3 layouts.

## Download

Prebuilt APKs are published on the [GitHub Releases](https://github.com/cubleapstudio/SquareWise/releases) page.

## Getting Started

```bash
git clone https://github.com/cubleapstudio/SquareWise.git
cd SquareWise
./gradlew test
./gradlew lintDebug :app:assembleDebug
```

## Contributing

Contributions are welcome! See [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines.

## License

Licensed under the [Apache License, Version 2.0](LICENSE). Copyright 2026 Cub Leap Studio.
