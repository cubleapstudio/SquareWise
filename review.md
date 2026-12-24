# Chess Lab project review

## Current direction

The app has been reshaped from the original child-focused “Chess Cub” concept into Chess Lab: an independent, offline-first training desk for an adult learner. The active product has no ads, accounts, purchases, paywalls, parental gates, or network dependency.

## Implemented

- Rebranded the visible app as **Chess Lab** with a graphite/blue analysis palette.
- Reworked the home screen around Learning Path, Practice vs. Engine, and Play a Match.
- Rewrote lesson, opponent, safety-coach, board, and game-review language around calculation and decision quality.
- Made all learning content and opponents available directly from navigation.
- Replaced the cartoon capture theatre with a compact analytical exchange card.
- Removed the billing SDK, billing gateways, Kingdom Pass screen, parental gate, entitlement state, and paywall navigation key.
- Kept progress and preferences local through Room and DataStore.
- Added a reachable Review Decisions history screen showing recent completed games, outcomes, move counts, dates, and turning-point headlines.
- Added step-through board reconstruction for saved games using the engine's legal-move replay, with Previous/Next controls and move notation.
- Added accessible replay-square descriptions and a local copy action for the saved move sequence.
- Removed the unused cloud-sync abstraction so the offline boundary is reflected in the source tree, not only in documentation.
- Removed legacy `isFree`/unlock metadata from curriculum and bot models so unrestricted availability is also represented in the domain model.
- Updated the product plan and privacy notes to match the independent offline app.

## Architecture review

The pure Kotlin engine remains the strongest part of the project. It is separated from the Android shell and has rule/perft coverage. The app layer uses Compose, Navigation 3, a shared application-owned audio manager, Room-backed progress/game storage, and DataStore preferences.

The main remaining structural rebrand is the internal package and class namespace (`com.chesscub`, `ChessCubDatabase`, and legacy filenames). Those are not user-visible, but a future namespace migration should be done as one deliberate change because it affects the application ID, stored data, tests, and any installed build.

## Highest-value next features

1. Expand replay into a post-game timeline with selectable turning points and deeper board annotations.
2. Spaced repetition for missed tactical motifs and lesson checkpoints.
3. PGN import/export and a searchable local game library.
4. Candidate-line analysis with evaluation-swing explanations.
5. Accessibility pass: TalkBack coordinates, larger type scale, and reduced-motion support.

## Verification

- `./gradlew test :app:assembleDebug --no-daemon` passed after paywall removal.
- `./gradlew test :app:assembleDebug :app:compileDebugAndroidTestKotlin --no-daemon` passed after adding the Review Decisions route and UI coverage.
- The same command passes after adding saved-game board replay.
- The same command passes after removing legacy availability metadata.
- Project code no longer emits the prior Compose clipboard deprecation warning; the final build only reports the host SDK XML compatibility warning.
- APK: `app/build/outputs/apk/debug/app-debug.apk`.
- The previous connected Android device installed and launched the APK successfully.
- Current host check: `adb devices -l` reports no devices, and no local AVD/emulator executable is available, so emulator installation is pending an emulator being started or connected.
