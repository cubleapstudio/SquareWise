# Chess Cub: Animated Board — Master Development Plan

> **Play Store Title:** `Chess Cub: Animated Board` (25/30 chars — fits Google Play's 30-char title limit)
> **Repository / Project ID:** `chess-cub` / `com.chesscub.app`
> **Target Platform:** Native Android (Kotlin + Jetpack Compose) — Google Play Store
> **Target Audience:** Ages 5+ (Pre-readers & Beginners) through Casual Families & Adults
> **Content Rating:** U/A (ESRB E / PEGI 3 — Zero gore, playful slapstick cartoon visuals)
> **Business Model:** Freemium (100% Offline-first, Zero Ads, Zero Tracking, One-time Lifetime Unlock behind Parental Gate + Google Play Pass post-launch)

---

## 1. Product Vision & Unique Selling Propositions (USPs)

**Chess Cub: Animated Board** turns learning chess into an inviting, storybook adventure where a 5-year-old can understand the board without needing to read fluently, while older kids and adults enjoy customizable AI opponents and optional slapstick capture animations.

1. **Designed for Ages 5+ First ("Zero-Reading-Required" UX)**
   - Tap-to-select & tap-to-move as the primary interaction (drag-and-drop supported optionally, since dragging across an 8×8 grid is error-prone for small fingers).
   - Friendly spoken voiceover hints (via Android `TextToSpeech` as an enhancement, always paired with bundled SFX chimes and visual highlights so the UX never depends on device TTS availability).
   - Progressive learning starting on **4×4 and 5×5 mini-boards** before graduating to the full 8×8 board.
2. **Visual Safety Coach ("Training Wheels")**
   - Colorblind-safe square indicators combining **color + shape**:
     - **Green Circle:** Safe legal move.
     - **Amber Shield / Warning Triangle:** Legal move, but an enemy piece attacks this square!
     - **Gold Star / Crown Ring:** Legal capture or winning tactical move.
   - Friendly Undo ("Oopsie! Let's try another move") and Explainable Hints ("Watch out! The enemy Horse can jump here!").
3. **Optional Cartoon Capture Theatre (U/A, Zero Gore)**
   - Chaturanga / Royal Kingdom cast:
     - **Rook → Armored Elephant**
     - **Knight → Brave Horse**
     - **Bishop → Wise Camel / Wizard Messenger**
     - **Queen → Royal Empress**
     - **King → Gentle Lion King**
     - **Pawn → Cheerful Tiny Soldier**
   - **Signature Animation Example (Rook captures Pawn):** The Armored Elephant lets out a playful trumpet, charges forward, and comically flattens/bonks the Soldier Pawn with spinning stars and a cartoon dust cloud (`POOF!`). The Soldier then pops unharmed into the side "Resting Camp" tray, waving or looking dizzy.
   - Toggleable in settings & in-game quick bar: **Always** | **Major Pieces Only** | **Off (Classic Slide)**.
4. **Customizable Computer Opponents**
   - **5 Named Animal Personas** ranging from ~200 ELO (*Sleepy Turtle*, makes playful mistakes) to ~1800+ ELO (*Wise Owl*).
   - **Custom Opponent Lab:** Fine-tune Skill Depth, Mistake/Blunder Rate (0–60%), Play Style (Curious/Aggressive vs. Cozy/Defensive), Think Speed, and **Piece Handicaps** (e.g., Bot starts without its Queen, or Kid starts with 2 Queens).
5. **Two-Player Pass-and-Play Mode**
   - Shared-device play for parent & child or siblings, with per-player optional Training Wheels (e.g., Kid keeps Visual Safety Coach ON while Parent plays with hints OFF).

---

## 2. Technical Architecture & Stack

### 2.1 Platform & Tooling
- **Language:** Kotlin (100% Kotlin codebase for core logic & UI)
- **UI Framework:** Jetpack Compose + Material 3 + Compose Animation (`Animatable`, `spring`, `Canvas`)
- **Vector & Character Animations:** Lottie (`lottie-compose`) + custom Compose `Canvas` particle/physics layers (dust clouds, spinning stars, impact rings, bounce physics)
- **Audio:** Android `SoundPool` (low-latency SFX: wooden clack, elephant trumpet, horse neigh, boing, chime) + `TextToSpeech` (optional spoken guidance with graceful fallback)
- **Local Persistence:** Jetpack DataStore (settings, unlocked worlds, star counts, custom bot presets) + Room (saved games, PGN history, puzzle progress, designed with a `profileId` column to support future multi-kid/classroom profiles)
- **Billing:** **Google Play Billing Library 9.x** (with `PendingPurchasesParams` enabled for one-time products and 3-day acknowledgement handling)
- **Min / Compile / Target SDK:**
  - `minSdk = 26` (Android 8.0)
  - `compileSdk = 36` / `targetSdk = 36` (Android 16 — meets current Play Store target API requirements; verify 16 KB page-size alignment for any transitive `.so` libraries)
- **Primary Physical Test Device:** Samsung Galaxy S25 Ultra (`RZCY21Z1LRK`) via ADB + Android Emulator for tablet/small-screen verification.

### 2.2 Streamlined 3-Module Gradle Architecture
Starting with **3 focused Gradle modules** keeps Gradle syncs fast while maintaining strict separation between pure-Kotlin game logic and Android UI:

```text
chess-cub/
├── core/
│   ├── engine/                  # Pure JVM Kotlin (no Android deps): StandardChessEngine, AI, QuestSession, Perft tests
│   └── data/                    # Android library: DataStore, Room DB, Billing 9.x entitlement manager
├── app/                         # Application entry, DI, Navigation, Compose UI organized by feature packages:
│   └── src/main/java/com/chesscub/app/
│       ├── audio/               # SoundPool SFX manager + TTS narrator with fallback
│       └── feature/
│           ├── home/            # Storybook Kingdom Map & Mode Selector
│           ├── board/           # Interactive Compose Board, Drag/Tap input, Visual Safety Coach overlays
│           ├── animations/      # Interruptible Capture Theatre engine, 6x6 matchup matrix, Lottie/Canvas FX
│           ├── academy/         # Guided quests, mini-board tutorials, "Cubby" the Lion Cub coach dialogues
│           ├── bots/            # Bot Persona carousel & Custom Opponent Lab sliders + handicaps
│           └── settings/        # Animation/Sound toggles, Parental Gate & Kingdom Pass store
└── docs/
    └── PLAN.md
```

---

## 3. Core Subsystem Design

### 3.1 Pure-Kotlin Chess Engine & Quest Wrapper (`:core:engine`)
- **`StandardChessEngine` (Strict FIDE & Geometry Core):**
  - Parameterized `BoardDimensions(rows, cols)` (4×4 to 8×8) backed by a compact `IntArray` mailbox representation.
  - Full standard rules: en passant, castling, pawn promotion (supporting multiple Queens cleanly in both FEN and evaluation), check, double check, pins, checkmate, stalemate, threefold repetition, 50-move rule, insufficient material.
  - **Safety Coach Analyzer:** `computeAttackMap(board, byColor)` and `classifyMoveSafety(board, move)` returning `SAFE`, `RISKY_UNDEFENDED`, `CAPTURE_FREE`, `CAPTURE_TRADE`, or `CHECK_MATE` with kid-friendly explanation tokens.
- **`QuestSession` (Curriculum Wrapper):**
  - Sits *above* `StandardChessEngine` so custom quest rules never pollute standard chess legality.
  - Adds kingless mini-board support, blocked-tile masks (fences/mud for Knight jumping), move limits, and custom win conditions (`CollectAllStars`, `ReachSquare`, `SurviveNTurns`).
- **Verification:** Standard **Perft** test suite (initial position depths 1–5; Kiwipete position depths 1–4; en passant & promotion edge-case FENs) must pass 100%.

### 3.2 Customizable AI Engine (`:core:engine`)
- **Search Core:**
  - Iterative deepening Negamax with Alpha-Beta pruning, MVV-LVA move ordering, killer heuristics, Zobrist hashing transposition table, and Quiescence search.
  - Piece-square tables and material evaluation must handle arbitrary Piece Handicaps (e.g., 0 Queens or 2+ Queens per side).
  - Runs asynchronously on `Dispatchers.Default` with configurable time budget (150ms–600ms + gentle artificial "thinking" delay).
- **Human-Like Mistake & Personality Layer:**
  - **Blunder / Oversight Chance:** Probability of ignoring an attacker on a square.
  - **Softmax Temperature:** Controls selection among top *N* legal moves.
  - **Aggression Bias:** Adjusts capture/check weights positively (Aggressive) or negatively (Cozy/Defensive).
  - **Mercy Filter (*Sleepy Turtle*):** If a young player hangs their Queen, *Sleepy Turtle* has a 70% chance of "not noticing" and playing a harmless developing move while *Cubby* the Coach whispers a gentle heads-up.
- **Bot Roster:**
  1. **Sleepy Turtle** (~200 ELO) — *Free*: Depth 1, high oversight/randomness, Mercy Filter ON.
  2. **Curious Squirrel** (~500 ELO) — *Free*: Depth 2, grabs shiny pieces, misses 2-move traps.
  3. **Brave Fox** (~900 ELO) — *Kingdom Pass*: Depth 3, solid openings & spots basic forks.
  4. **Clever Badger** (~1350 ELO) — *Kingdom Pass*: Depth 4 + quiescence, defends well.
  5. **Wise Owl** (~1800+ ELO) — *Kingdom Pass*: Full tactical & positional search.
  6. **Custom Bot Lab** — *Kingdom Pass* (with a free preview against *Sleepy Turtle* handicaps).

### 3.3 Interruptible Capture Theatre (`feature/animations`)
- **Non-Blocking State Machine:**
  - `IDLE` → `PIECE_SLIDING` (180ms spring) → `CAPTURE_THEATRE` (850ms–1200ms) → `SETTLED` (captured piece hops into Resting Camp tray).
  - Driven by a single coroutine `Job` with a `skipRequested` signal: tapping anywhere immediately cancels the Lottie/Canvas job, stops the active `SoundPool` stream ID, and snaps the board & tray cleanly to `SETTLED`.
- **Tier 1 Signature Hero Animations (MVP):**
  1. **Rook (Elephant):** Charges with ground shake, trumpets, squashes victim into a cartoon pancake with spinning stars & `POOF!` dust cloud.
  2. **Knight (Horse):** High-arc leap, `BOING!` landing, pops victim away like a cork.
  3. **Queen (Empress):** Golden sparkle twirl, gentle scepter tap turning victim into confetti/butterflies.
  4. **Bishop (Camel/Wizard):** Smooth slide, colorful bubble/magic whirl floats victim off-board.
  5. **Pawn (Soldier):** Cheerful shield-bump (`BONK!`).
  6. **King (Lion):** Friendly royal roar / gentle paw-boop.

### 3.4 "Cub Academy" Curriculum (`:core:engine` + `feature/academy`)
6 progressive worlds, 6–8 bite-sized levels each (~40 handcrafted interactive levels), plus an interactive **Board Setup** activity:
1. **World 1 — The Tiny Soldiers (Pawns) & Board Basics** *(Free)*: Interactive "Light square on the right!" & "Queen on her own color!" board setup puzzle, 1–2 step pawn moves on 4×4 boards, diagonal captures, promotion.
2. **World 2 — The Friendly Elephants (Rooks)** *(Free)*: Straight-line dashes, star collection, Visual Safety Coach intro.
3. **World 3 — The Garden Sliders (Bishops)** *(Kingdom Pass)*: Diagonal paths, light vs. dark squares.
4. **World 4 — The Jumping Horses (Knights)** *(Kingdom Pass)*: "Two steps + one turn!", hopping over fences on 5×5 boards.
5. **World 5 — The Royal Family (Queen & King)** *(Kingdom Pass)*: Queen's moves, escaping Check, first Checkmates on 6×6 boards.
6. **World 6 — Secret Moves & Full Kingdom** *(Kingdom Pass)*:
   - **Castling ("King & Elephant's Cozy Swap"):** Interactive walkthrough of Kingside & Queenside castling, plus when castling is *not* allowed (moving through check or after King/Rook has moved).
   - **En Passant ("Sneaky Side-Step"):** Step-by-step puzzle showing when a Pawn can capture an enemy Pawn that just double-stepped beside it—and why it only works on the very next turn.
   - **Full 8×8 Board Setup & Graduation:** Placing all pieces on an empty 8×8 board and playing a full starter match!

---

## 4. Monetization Strategy & Families Policy Compliance

### 4.1 Ethical Monetization Model (Zero Ads, Zero Subscriptions)
- **Free Forever Tier:**
  - Cub Academy **Worlds 1 & 2** (Pawns & Elephants/Rooks)
  - Full 8×8 Play vs. **Sleepy Turtle** & **Curious Squirrel**
  - **2-Player Pass-and-Play** with Visual Safety Coach
  - 1 Storybook Kingdom Theme + Core Capture Animations
- **Kingdom Pass (Core One-Time Lifetime Unlock — Behind Parental Gate):**
  - **Pricing:** ₹249–₹299 (India PPP) / **$7.99–$9.99** (Tier-1: US/UK/EU) — *"Pay once, play forever. No ads, no subscriptions."* Positioned against \$59/year kids chess subscriptions, a one-time \$7.99–\$9.99 unlock remains a clear bargain for Western parents while nearly doubling net take-home per sale.
  - **Unlocks:** Cub Academy **Worlds 3–6**, all **5 Animal Bots**, **Custom Bot Lab** (sliders, handicaps, saved bots), and core Kingdom Board/Piece Themes & Capture Animations.
- **Post-v1.0 Upsell & Growth Levers (v1.2+):**
  - **Optional Theme & Animation Packs (₹149 / \$2.99 each):** *Dino Kingdom*, *Space Cadets*, *Royal Chaturanga Classics* — lets happiest buyers support a second or third time without ever forcing a subscription.
  - **Google Play Pass:** Apply for inclusion post-launch (high-leverage organic discovery among parents; zero-ads architecture already qualifies).
  - **Classroom / Family Profiles:** Multi-profile local progress tracking on shared tablets.

### 4.2 Google Play Families Policy & Compliance Checklist
1. **Zero Ads & Zero Tracking SDKs:** No AdMob, no Firebase Analytics, no third-party tracking. Explicitly strip `com.google.android.gms.permission.AD_ID` in `AndroidManifest.xml` using `tools:node="remove"`.
2. **Parental Gate:** Randomized adult prompt (e.g., *"Parents only: What is 7 × 4?"*) required before any Google Play Billing flow, Store screen, or external link.
3. **Privacy & Data Safety:** 100% local storage, zero PII, no microphone/camera permissions. Host a static Privacy Policy page (GitHub Pages).
4. **Play Console Admin & Release Engineering:**
   - Complete **trader / non-trader declaration** in Play Console.
   - Signed `.aab` with R8 minification, resource shrinking, Play App Signing, and verified 16 KB page-size alignment.

---

## 5. Phased Development Roadmap

| Phase | Milestone | Key Deliverables | Verification Gate |
| :--- | :--- | :--- | :--- |
| **Phase 0** | **Repo & 3-Module Bootstrap** | Git repo (`chess-cub`), Kotlin + Compose project (`com.chesscub.app`), `compileSdk/targetSdk = 36`, `:core:engine`, `:core:data`, `:app`, strip `AD_ID`. | `./gradlew assembleDebug` + app launches on S25 Ultra (`RZCY21Z1LRK`). |
| **Phase 1** | **Pure Chess Engine & Quest Core** | `StandardChessEngine` (4×4–8×8, FIDE rules, Safety Coach) + `QuestSession` wrapper. | 100% pass on Perft (initial d1–5, Kiwipete d1–4) + handicap & quest unit tests. |
| **Phase 2** | **Interactive Board & Kid-First UX** | Responsive Compose board, Tap-Tap + Drag, color+shape Safety Coach overlays, Undo/Hint, `SoundPool` + TTS fallback. | Playable 2-player Pass-and-Play on S25 Ultra; layout checks across phone & tablet. |
| **Phase 3** | **Customizable AI & Bot Lab** | Negamax/Alpha-Beta engine, 5 Personas (incl. *Sleepy Turtle* Mercy Filter), Custom Bot Lab sliders & handicaps. | Depth-4 move <500ms; tactical sanity tests pass on *Wise Owl* & intentional oversight verified on *Sleepy Turtle*. |
| **Phase 4** | **Capture Theatre & Storybook Art** | Cartoon vector/Lottie pieces, **Elephant Trample** & 6 piece-type animations, interruptible audio/animation job, Resting Camp tray, toggles. | Smooth 60fps on S25 Ultra + tap-to-skip cleanly cancels visuals & SFX. |
| **Phase 5** | **Cub Academy Curriculum** | 6 Worlds (~40 levels), Cubby mascot tips, Room/DataStore persistence (`profileId`-ready). | Full playthrough of Worlds 1–6 & persistence verified across app restarts. |
| **Phase 6** | **Billing 9.x, Compliance & Launch** | Parental Gate, Google Play Billing 9.x (*Kingdom Pass*), tablet/foldable polish, TalkBack pass, signed `.aab`, Play Console internal test track. | Play Billing test track purchase/restore verified + Pre-launch report clean. |

---

## 6. Immediate Next Steps (Phase 0)

1. Authorize USB Debugging on the connected **Samsung Galaxy S25 Ultra** (`RZCY21Z1LRK`).
2. Scaffold the 3-module Kotlin + Jetpack Compose project (`com.chesscub.app`, `compileSdk = 36`, `targetSdk = 36`).
3. Run the first build and verify launch on the S25 Ultra.