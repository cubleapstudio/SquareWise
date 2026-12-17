# Chess Cub Project Review

## Current assessment

This is a promising prototype. The pure Kotlin chess engine is well separated and has unusually good perft and edge-case coverage. The Android UI has a clear kid-friendly identity. However, the project is not release-ready because billing, entitlement enforcement, persistence, lifecycle management, and parts of the test suite are still incomplete.

## Priority 0 — release blockers

### 1. Replace fake billing

`LocalPlayBillingPreview` unlocks Kingdom Pass immediately without Google Play verification. It is wired into production navigation in `app/src/main/java/com/chesscub/app/Navigation.kt` and implemented in `core/data/src/main/kotlin/com/chesscub/data/BillingGateway.kt`.

Implement:

- Real `BillingClient`
- Product detail loading and localized pricing
- Purchase acknowledgement
- Pending purchase handling
- Purchase restore/query on startup
- Entitlement verification
- Removal of “Reset Pass (Dev Preview)” from release builds

### 2. Enforce paid-content locks

The academy displays `PASS`, but quest rows still open unconditionally. Paid quests can therefore be accessed without unlocking Kingdom Pass. Paid bots and the Custom Bot Lab need the same protection.

Enforce entitlement in both places:

- UI: show a lock/paywall and disable or redirect the action
- Domain/navigation: reject unauthorized access so the UI cannot be bypassed

### 3. Add real persistence

The plan promises DataStore and Room, but the implementation currently uses raw `SharedPreferences` in `AcademyProgressRepository`.

Add:

- DataStore for settings and entitlements
- Room for saved games, PGN/history, and profiles
- Atomic updates and migration/versioning
- Persistence for sound, voice, animation mode, training wheels, and bot presets

### 4. Configure release signing

The release build currently succeeds only as an unsigned artifact. Add environment/local-property based signing configuration and CI validation without committing secrets.

## Priority 1 — correctness and architecture

### 5. Fix threefold repetition semantics

`ChessBoard.toPositionKey()` always includes the en-passant target. Under chess repetition rules, an en-passant target should distinguish positions only when a legal en-passant capture is available. Otherwise, false repetition results are possible.

Add a regression test with an irrelevant en-passant target.

### 6. Make bot execution race-safe

`ChessBoardViewModel` reads the board for AI computation and applies the result later. A reset, undo, or other transition can occur in between.

Use a generation/token or expected position key:

1. Capture the current position key before starting AI work.
2. Compute the move.
3. Apply it only if the position key is unchanged.
4. Cancel and replace bot jobs on every state-changing action.

### 7. Fix audio lifecycle ownership

`AndroidSoundAndVoiceManager` creates `SoundPool` and `TextToSpeech` instances. Navigation remembers audio managers, but there is no matching `DisposableEffect`; repeated screen navigation can leak resources or create duplicate managers.

Also:

- Delete or reuse synthesized WAV cache files
- Handle TTS initialization failure and release races
- Centralize audio ownership in an application-level service

### 8. Split the board ViewModel

`ChessBoardViewModel` currently owns chess history, audio, animations, bot scheduling, coaching, undo, and presentation strings. Extract separate responsibilities:

- `GameSession` or reducer for chess state/history
- Bot turn controller
- Audio effect coordinator
- Capture animation state
- Coaching/message formatter

## Priority 1 — test quality

### 9. Repair the stale Android UI test

`app/src/androidTest/java/com/chesscub/app/ui/main/MainScreenTest.kt` calls an old `MainScreen(FAKE_DATA)` API. The standard `test` task does not compile or run `androidTest`, so this stale test is currently hidden.

Update it to test the current `MainScreen` or `ChessCubHomeContent` API, and run the Android test task in CI.

### 10. Fix weak ViewModel tests

`MainScreenViewModelTest` has two tests that both assert only `Loading`, including the test named `uiState_onItemSaved_isDisplayed`.

Add coverage for:

- Success state
- Error state
- Repository emissions
- Academy locks
- Parental gate behavior
- Billing outcomes
- Settings persistence
- Navigation behavior

### 11. Add device/integration coverage

Test:

- Rotation and process death
- Small phones, tablets, and foldables
- TalkBack/content descriptions
- Promotion dialog
- Capture animation skip
- Bot undo/reset races
- Purchase restore and pending purchases
- Offline launch and corrupted local data

## Priority 2 — product and maintainability

### 12. Track implementation status against the plan

Several plan claims exceed the current implementation. Maintain a feature status matrix so the project does not imply production support for unfinished features.

| Area | Current state |
|---|---|
| Chess rules | Strong prototype, well tested |
| AI | Basic depth-limited search; planned transposition/killer heuristics are not present |
| Academy | Functional prototype |
| Persistence | SharedPreferences only |
| Billing | Local fake preview |
| Audio | Synthesized runtime sounds |
| Cloud sync | Stub |
| Release signing | Not configured |

### 13. Clean lint warnings

Lint passes, but reports:

- `SharedPreferences.edit` KTX suggestions
- Modifier parameter ordering
- Unused backup resources
- Launcher icon issues
- Dependency updates

Clean these before release where practical.

## Verified baseline

The following commands passed during review:

```text
./gradlew test --no-daemon
./gradlew lintDebug :app:assembleRelease --no-daemon
```

The release artifact is currently unsigned, and the Android instrumented test suite was not run on a connected device.

## Recommended implementation order

1. Real billing and entitlement enforcement
2. Persistence migration to DataStore/Room
3. Bot/state race protection
4. Audio lifecycle ownership
5. Repair and expand tests
6. Release signing, device testing, and lint cleanup
