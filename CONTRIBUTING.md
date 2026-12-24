# Contributing to SquareWise

Thank you for your interest in contributing to **SquareWise — Chess Laboratory** by **Cub Leap Studio**!

## Getting Started

1. Fork the repository (`https://github.com/cubleapstudio/SquareWise`) and create a feature branch from `main`.
2. Open the project in Android Studio (or use Gradle from the command line).
3. Make your changes, keeping modules focused:
   - `:core:engine` — pure Kotlin chess rules, PGN/FEN codecs, ELO calculation, curriculum, analysis, and AI (no Android dependencies).
   - `:core:data` — Room database, DataStore settings, and repositories.
   - `:app` — Jetpack Compose UI, ViewModels, navigation, audio, and theming.

## Verification

Before opening a pull request, please run:

```bash
./gradlew test
./gradlew lintDebug :app:assembleDebug
```

Include unit tests for any engine, analysis, or ViewModel changes.

## Pull Requests

- Keep PRs focused on a single bug fix, feature, or improvement.
- Describe what changed and how it was verified.
- By submitting a contribution, you agree that your work will be licensed under the [Apache License 2.0](LICENSE).
