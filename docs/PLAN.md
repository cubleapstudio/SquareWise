# Chess Lab Product Plan

Chess Lab is an offline-first Android training workspace for chess improvement. It should be calm, fast, private, and useful from the first launch: no account, purchase, advertisement, network connection, or setup flow.

The board is the primary surface. Analysis and explanation support the user's decision-making rather than becoming a separate, disconnected study experience.

## Product goals

1. Make regular chess practice easy to start and revisit.
2. Explain moves in terms of a reusable idea, such as a loose piece, a hanging square, king safety, or forcing sequence.
3. Keep every feature functional offline and preserve user progress on the device.
4. Use one coherent visual and interaction language across lessons, matches, and review.
5. Make the board and analysis controls accessible with TalkBack, keyboard navigation where available, and reduced motion.

## Core experience

### Learning Path
- Progressive lessons for board fundamentals, piece movement, tactics, special rules, checkmate, and endgames.
- Local `Recommended next` selection based on the earliest incomplete or not-yet-mastered quest.
- Fast retry and undo while a quest is in progress.
- Star outcomes and quest progress stored locally.

### Practice vs. Engine
- Adjustable opponent depth, blunder rate, play style, and piece handicap.
- Clear setup before the match starts.
- Move coaching that explains legal moves, threats, captures, and tactical opportunities.
- Fast undo, hints, promotion handling, and match result saving.

### Play a Match
- Local pass-and-play for two players on one device.
- Optional move-safety coaching.
- Completed games saved automatically for later review.

### Review Decisions
- Game history with result, move count, date, mode, and turning-point headline.
- Board replay with Previous/Next controls and algebraic move notation.
- Accessible square descriptions and local move-sequence copying.
- Turning-point and annotation data derived by the Kotlin engine.

## Product principles

- **Offline first:** all application features work without a server or user account.
- **Teach a decision:** an explanation should describe why a move is useful or harmful and identify the pattern to remember.
- **Board first:** compact cards and annotations should not obscure the position.
- **Private by default:** progress, preferences, and saved games remain on-device.
- **No dark-friction patterns:** no billing, paywalls, ads, unlock schedules, notifications, or artificial daily streak pressure.
- **Respect attention:** animation and sound are optional, cancelable, and never required to understand the position.
- **Preserve intended behavior:** the engine remains the source of truth for rules, replay, and position analysis.

## Technical architecture

- Android shell: Kotlin, Jetpack Compose, and Navigation 3.
- Rules and analysis: pure Kotlin under `:core:engine`.
- Persistence: Room under `:core:data`, with DataStore for local preferences.
- Board UI, navigation, and platform integrations: `:app`.
- Audio: one application-owned manager with explicit cancellation on navigation and reset.
- Internal package names may retain legacy `com.chesscub` identifiers until a coordinated migration.
- No cloud, billing, entitlement, analytics, or remote configuration dependency.

### Module boundaries

1. `:core:engine` owns chess rules, FEN/position data, legal moves, replay, quest sessions, bot logic, and evaluation summaries.
2. `:core:data` owns Room entities, DAOs, migrations, DataStore preferences, and repository APIs.
3. `:app` maps engine/domain state into Compose UI and coordinates lifecycle, navigation, audio, and platform services.
4. Engine-independent Android behavior should stay in `:app` or `:core:data`; Android types should not enter the chess engine.

## Current implementation state

Last updated: 2026-12-24.

### Completed

- Rebranded the active product as **Chess Lab** with an independent graphite/blue UI language.
- Removed child-focused mascot/story presentation and the prior animated capture experience.
- Removed billing, paywall, parental-gate, entitlement, and cloud-sync implementation.
- All curriculum and opponent content is available without restrictions.
- Added Learning Path, Practice vs. Engine, Play a Match, and Review Decisions to the home experience.
- Added local `Recommended next` lesson selection.
- Added Room-backed quest progress and saved completed games.
- Added saved-game replay with Previous/Next controls, move notation, accessible square descriptions, and move-sequence copying.
- Removed legacy unlock metadata from curriculum and bot models.

### Verified state

The complete baseline should pass before merge and release:

```text
./gradlew test :app:assembleDebug :app:compileDebugAndroidTestKotlin --no-daemon
```

Additional release checks:

```text
./gradlew lintDebug :app:assembleRelease --no-daemon
```

- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.
- Release APK: `app/build/outputs/apk/release/app-release-unsigned.apk`.
- Unit and engine suites, Android UI-test compilation, and debug/release builds have passed in the current project state.
- Connected-device verification depends on an available device or emulator.

## Roadmap

### Phase 1: Review quality

**Status:** Complete for the implementation baseline. Saved-game replay reconstructs
chronological turning points from UCI move history, highlights the active move,
supports selectable timeline cards, and provides search plus newest/oldest sorting.

Build from the existing `MoveRecord`, `TurningPoint`, and `GameSummaryAnalyzer` model.

**Deliverables**
- A chronological turning-point timeline rather than a single stored headline.
- Turn and ply selection by tapping a timeline item.
- Board annotations for the previous move, check, capture, and evaluation swing.
- A concise explanation for tactical and positional changes.
- Search and sort controls for saved games.

**Acceptance criteria**
- Every turning point links to a valid ply and reconstructs the board state.
- Replay can navigate from the start through the final position without move-sequence duplication.
- Large evaluation swings are ordered and de-duplicated deterministically.
- Unit tests cover checkmate, capture, opening, and no-swing edge cases.
- A 200-game history remains responsive and never replays on the wrong background thread.

### Phase 2: Retention and spaced practice

**Status:** Implementation baseline complete. Quest outcomes now update a local
spaced-repetition schedule; failures are due in 10 minutes and successful reviews
increase deterministic intervals. The Learning Path lists and opens each due checkpoint
for retry.

Create a local spaced-repetition queue from missed lesson checks and tactical motifs.

**Deliverables**
- Stable motif identifiers for lessons and review positions.
- Scheduling metadata for due time, interval, lapses, and last result.
- A compact daily practice surface with only positions due now or intentionally selected.
- Re-attempt and "already understood" outcomes.

**Acceptance criteria**
- Scheduling remains local and survives process/development restarts.
- The algorithm is deterministic and covered with fixed-clock tests.
- Repeated failures shorten the interval; successful reviews lengthen it.
- Completing or deleting a position cannot corrupt quest progress or saved-game history.

### Phase 3: Portable game library

**Status:** Implementation baseline complete. Local PGN export and text-based import are
available in the review library. Imports are validated against the engine, stored as
existing UCI move history, and skipped when an identical event/move sequence already
exists. FEN-started games, promotions, en passant, castling, disambiguation, and
tagged results now have focused codec coverage.
Review search now includes event, result, turning point, bot, move sequence, and date;
the filtered review set can be exported as PGN to the local clipboard.

Complete PGN support on top of the saved-game entity.

**Deliverables**
- PGN import with validation and a clear partial-import summary.
- PGN export for one game and for a filtered selection.
- Search by player, result, date, opponent, and move text.
- User-visible import/export operations in the review area.

**Acceptance criteria**
- Valid headers and SAN moves are parsed consistently with the engine.
- Invalid encodings, illegal moves, and unsupported variants fail safely with actionable text.
- Import creates no duplicate game unless the user explicitly requests import.
- Export round-trips through the app and preserves the replayable move sequence.
- Room schema changes use explicit migrations and migration tests.

### Phase 4: Candidate-line analysis

**Status:** Complete for the implementation baseline. The engine provides deterministic
candidate-line generation, configurable depth, mate/centipawn scores, principal
variations, and cancellation. The board exposes Analyze/Stop controls and candidate
cards, with unit and connected Compose coverage.

Add an analysis panel without coupling it to the UI thread or lifecycle.

**Deliverables**
- Configurable depth and line count.
- Principal candidate lines with SAN and centipawn/mate display.
- Evaluation swing explanation tied to the selected candidate.
- Cancellation on navigation or new search.

**Acceptance criteria**
- Changing depth or position cancels stale searches.
- Candidate ordering is stable and state is not reported after a search is canceled.
- Mate scores are visually distinct from centipawn scores.
- Engine tests validate line results for fixed positions; UI tests cover loading, complete, and canceled states.

### Phase 5: Accessibility and interaction quality

**Status:** Implementation baseline complete. Board squares expose piece, selection,
check, hint, last-move, and coaching state to TalkBack. Splash and capture motion
respect Android's animator-duration reduced-motion setting. Primary content remains
scrollable and uses text growth rather than fixed-height clipping.

Extend the existing replay accessibility and responsive UI.

**Deliverables**
- TalkBack labels for every board square and piece.
- Move-origin and move-target announcements.
- Larger text and touch targets under system font scaling.
- Reduced-motion mode for board and transition effects.
- Explicit non-color cues for checks, captures, and selected pieces.

**Acceptance criteria**
- Critical actions have 48dp-or-larger targets and accessible names.
- The board can be operated and reviewed with TalkBack.
- Long text and 200% font scaling do not clip primary controls.
- Reduced-motion preference disables nonessential animation.
- Accessibility scans and Compose UI tests cover the primary routes.

## Engineering gates

Before a feature is considered complete:

1. Add focused engine tests for chess-rule or analysis behavior.
2. Add repository or migration tests for persisted behavior.
3. Add ViewModel and Compose coverage for state changes and primary actions.
4. Run the baseline verification command and lint.
5. Verify keyboard/back behavior and lifecycle cancellation.
6. Verify the feature on a small phone, a large phone/tablet layout, and TalkBack-enabled device/emulator.

For a feature that changes Room data:
- bump the schema version;
- add a migration with an identity or no-op fallback only when justified;
- add migration tests;
- add crash/recovery and large-history smoke tests.

## Recommended next work

No implementation phase remains in the roadmap. The next work, if any, should be
targeted product hardening rather than a broad feature phase:

1. Exercise every primary route at 200% font scale and with TalkBack on a real device.
2. Add full-library PGN and spaced-review Compose/instrumentation coverage.
3. Run the Room migration test and application smoke test on additional devices and OS levels.
4. Use the optional namespace migration only as a separate change, because it affects
   the application ID and installed-data compatibility.

Rule-engine regressions and data-loss risks remain higher priority than visual or
feature polish.

## Handoff and maintenance

- Final baseline passed: unit tests, lint, debug/release builds, Android UI-test
  compilation, and connected app/data instrumentation.
- Verified on connected device `RZCY21Z1LRK`: the debug APK installed, remained
  running, and was the foreground activity.
- Keep current verification artifacts in the expected `build/outputs` locations.
- Do not present a release build as device-tested unless it was installed and launched on a real device or emulator.
- Preserve progress compatibility unless a Room migration is explicitly planned.
- Treat the legacy namespace as a migration project, not a piecemeal cleanup. It affects the application ID, database, tests, assets, and installed builds.
- Update this plan after each phase with the verified state, known limitations, and next measurable slice.
