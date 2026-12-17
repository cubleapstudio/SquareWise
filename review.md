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

## Second review — December 17, 2026

### Improvements confirmed

The follow-up changes successfully addressed several earlier findings:

- Academy and bot paid-content checks were added in navigation and UI.
- Bot moves now use a generation counter and expected position key to avoid stale asynchronous moves.
- Audio ownership moved to `ChessCubApplication` instead of creating managers per destination.
- The threefold repetition position-key handling was improved and regression coverage was added.
- The stale Android home-screen test was repaired.
- The weak `MainScreenViewModel` tests now cover success and error states.
- Character-specific capture sounds and castling audio were added.

Verification remains green:

```text
./gradlew test lintDebug :app:assembleRelease --no-daemon
```

### Remaining release blockers

#### 1. Live billing is still not implemented

Production navigation still constructs `LocalPlayBillingPreview`, and that class grants the entitlement immediately. The app can therefore unlock Kingdom Pass without a Google Play purchase.

Implement and wire a real `BillingClient` before release. The current fake gateway must be debug-only, and product pricing should come from Play rather than hardcoded text. Add purchase acknowledgement, pending-purchase handling, restore/query-on-startup, and entitlement verification.

#### 2. The parental gate is not attached to the billing operation itself

Normal entry points use the gate, but `KingdomPassScreen` accepts a `BillingGateway` and can invoke purchase directly. Make the purchase-capable route require a verified parent session or put the gate inside the purchase flow so every path is protected.

#### 3. Local entitlement must not be trusted after backup/restore

`allowBackup="true"` is enabled, but `backup_rules.xml` and `data_extraction_rules.xml` are not referenced in the manifest and do not exclude the local entitlement. A backed-up `kingdom_pass_unlocked=true` could be restored to another device.

Use explicit backup/data-extraction rules and exclude entitlement authority, or better, treat Google Play purchase state as the only source of truth and use local state only as a cache.

#### 4. Release signing remains unconfigured

The release build succeeds, but the generated release artifact is still unsigned. Add secure signing configuration and CI validation.

### New correctness issues

#### 5. Undo and New Game do not stop active capture audio

`onCaptureAnimationFinished()` stops the active stream, but `onUndo()` and `onNewGame()` clear `activeCaptureEvent` without stopping its stream. A skipped/reset capture can continue playing after the overlay disappears.

Centralize capture cancellation, for example with `stopActiveCaptureAudio()`, and call it from every state transition that clears the event.

#### 6. Remove the always-true condition warning

The release compile reports an always-true condition in `ChessBoardViewModel.kt` around the capture sound selection. `shouldShowCaptureTheatre` already implies that both `capturedPiece` and `attackingPiece` are non-null, so simplify the branch and let Kotlin smart-cast the values.

#### 7. Application audio cleanup relies on `onTerminate()`

`ChessCubApplication` releases audio from `onTerminate()`, which is not called for normal production Android process shutdown. The app-level manager is a good ownership improvement, but cleanup should use an explicit lifecycle-aware owner or tolerate process teardown without relying on `onTerminate()`.

### Remaining quality work

- The project still uses `SharedPreferences` rather than the planned DataStore/Room architecture.
- `KingdomPassScreen` displays the product ID in the purchase button instead of a localized Play price.
- Lint still reports modifier ordering, unused backup resources, launcher icon problems, and dependency-update warnings.
- The instrumented UI test was repaired but has not been run on a connected device in this review.
- The release artifact should be tested on real small-phone, tablet, foldable, TalkBack, offline, and process-death scenarios.

### Recommended next order

1. Implement real billing and make entitlement authoritative from Play.
2. Wire backup/data-extraction rules and protect entitlement state.
3. Fix capture-audio cancellation and the compiler warning.
4. Configure signing and run instrumented/device tests.
5. Migrate persistence to DataStore/Room and clean remaining lint warnings.
