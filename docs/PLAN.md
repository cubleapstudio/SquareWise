# Chess Cub: Animated Board — Master Development Plan

> **Play Store Title:** `Chess Cub: Animated Board` (25/30 chars — fits Google Play's 30-char title limit)
> **Repository / Project ID:** `chess-cub` / `com.chesscub.app`
> **Target Platform:** Native Android (Kotlin + Jetpack Compose) — Google Play Store
> **Target Audience:** Ages 5+ (Pre-readers & Beginners) through Casual Families & Adults
> **Content Rating:** U/A (ESRB E / PEGI 3 — Zero gore, playful slapstick cartoon visuals)
> **Business Model:** Freemium (100% Offline-first, Zero Ads, Zero Tracking, One-time IAP behind Parental Gate)

---

## 1. Product Vision & Unique Selling Propositions (USPs)

**Chess Cub: Animated Board** turns learning chess into an inviting, storybook adventure where a 5-year-old can understand the board without needing to read fluently, while older kids and adults enjoy customizable AI opponents and optional slapstick capture animations.

1. **Designed for Ages 5+ First ("Zero-Reading-Required" UX)**
   - Tap-to-select & tap-to-move as the primary interaction (drag-and-drop supported optionally, since dragging across an 8×8 grid is error-prone for small fingers).
   - Friendly spoken voiceover hints (via Android `TextToSpeech` + pre-bundled gentle audio cues) paired with clear iconography.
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
- **Audio:** Android `SoundPool` (low-latency SFX: wooden clack, elephant trumpet, horse neigh, boing, chime) + `TextToSpeech` (kid-friendly spoken guidance)
- **Local Persistence:** Jetpack DataStore (Preferences/Proto for settings, unlocked worlds, star counts, custom bot presets) + Room (saved games / PGN history / puzzle progress)
- **Billing:** Google Play Billing Library (v7+) for the single one-time IAP (*Kingdom Pass*)
- **Min / Compile / Target SDK:**
  - `minSdk = 26` (Android 8.0 — covers >96% active Play Store devices, modern adaptive icons & notification channels)
  - `compileSdk = 36` / `targetSdk = 35` or `36` (matching Play Store annual target API requirements; local SDK has `android-34` and `android-36` installed)
- **Primary Physical Test Device:** Samsung Galaxy S25 Ultra (`RZCY21Z1LRK`) via ADB + Android Emulator for tablet/small-screen verification.

### 2.2 Modular Package Architecture
Organizing into clean Gradle modules (or well-isolated packages under `app` initially, modularizing as it grows) ensures pure unit testing of chess rules and AI without Android framework dependencies:

```text
chess-cub/
├── app/                         # Application entry, DI, Navigation, Billing (com.chesscub.app)
├── core/
│   ├── chess/                   # Pure Kotlin: variable-size board (4x4..8x8), legal moves, FEN, PGN, attack maps
│   ├── ai/                      # Pure Kotlin: Configurable Alpha-Beta + Quiescence + Persona Mistake Injector
│   ├── curriculum/              # Worlds 1-6 definitions, puzzle validator, star grading
│   ├── audio/                   # SoundPool SFX manager + kid-friendly TTS narrator
│   └── data/                    # DataStore settings, Room DB, Kingdom Pass entitlement cache
├── feature/
│   ├── home/                    # Storybook Kingdom Map & Mode Selector
│   ├── board/                   # Interactive Compose Board, Drag/Tap input, Visual Safety Coach overlays
│   ├── animations/              # Capture Theatre engine, 6x6 matchup matrix, particle/sprite/Lottie controller
│   ├── academy/                 # Guided quests, mini-board tutorials, "Cubby" the Lion Cub coach dialogues
│   ├── bots/                    # Bot Persona carousel & Custom Opponent Lab sliders + handicaps
│   └── settings/                # Animation toggles, Sound/Voice toggles, Parental Gate & Kingdom Pass store
└── docs/
    └── PLAN.md
```

---

## 3. Core Subsystem Design

### 3.1 Pure-Kotlin Chess Engine (`core/chess`)
Must support **both standard 8×8 chess and mini-boards (4×4, 5×5, 6×6)** for Cub Academy lessons!
- **Board Representation:** Parameterized `BoardDimensions(rows, cols)` backed by a compact `IntArray` (mailbox representation with piece encoding: empty, color, piece type, hasMoved flag).
- **Full Standard Rules:**
  - En passant target tracking, castling rights (kingside/queenside), pawn promotion (kid-friendly big visual picker defaulting/highlighting Queen).
  - Check, double check, pinned piece detection, checkmate, stalemate, threefold repetition, 50-move rule, insufficient material.
  - **Custom Quest Rules:** Support "Kingless mini-boards" (e.g., *Rook collects 3 stars in 4 moves*), obstacle tiles (fences/mud for Knight jumping lessons), and piece-move counters.
- **Safety Coach Analyzer:**
  - `computeAttackMap(board, byColor)` → returns which squares are attacked and by which piece(s).
  - `classifyMoveSafety(board, move)` → tags each legal move as `SAFE`, `RISKY_UNDEFENDED` (moving into attack without defender), `CAPTURE_FREE` (winning material), `CAPTURE_TRADE`, or `CHECK_MATE`.
  - Generates kid-friendly explanation tokens (e.g., `ThreatenedBy(Knight)` → *"Watch out! The enemy Horse can jump here!"*).
- **Verification:** Standard **Perft** test suite (depths 1–5 from initial & Kiwipete positions) to guarantee 100% bug-free legal move generation.

### 3.2 Customizable AI Engine (`core/ai`)
To deliver bots that feel genuinely fun for a 5-year-old (not robotic) *and* challenging up to ~1800+ ELO:
- **Search Core:**
  - Iterative deepening Negamax with Alpha-Beta pruning, MVV-LVA move ordering, killer heuristics, Zobrist hashing transposition table, and Quiescence search for captures.
  - Runs asynchronously on `Dispatchers.Default` with configurable time/node budget (typically 150ms–600ms + artificial "thinking" delay so kids see the bot's turn naturally).
- **Human-Like Mistake & Personality Layer:**
  - Rather than just reducing search depth to 1 (which still never misses hanging pieces!), the AI scores top *N* legal moves and applies a **Persona Policy**:
    - **Blunder / Oversight Chance:** Probability of ignoring an attacker on a square (simulating a beginner forgetting to look at the Bishop across the board!).
    - **Softmax Temperature:** Controls how likely the bot picks the 2nd, 3rd, or random legal move instead of the engine-best move.
    - **Aggression Bias:** Multiplies capture/check bonuses positively (Aggressive) or negatively (Cozy/Defensive).
    - **Checkmate Mercy (Optional Kid Mode):** Lowest bots won't ruthlessly hunt a 5-year-old with obscure mates-in-3 if a gentler move exists, or can trigger a gentle "Are you sure?" nudge via **Cubby** the Coach.
- **Bot Roster:**
  1. **Sleepy Turtle** (~200 ELO) — Free: Depth 1, high oversight/randomness, loves peaceful moves.
  2. **Curious Squirrel** (~500 ELO) — Free: Depth 2, grabs shiny pieces, misses 2-move traps.
  3. **Brave Fox** (~900 ELO) — Free: Depth 3, solid openings & spots basic forks.
  4. **Clever Badger** (~1350 ELO) — *Kingdom Pass*: Depth 4 + quiescence, defends well.
  5. **Wise Owl** (~1800+ ELO) — *Kingdom Pass*: Full tactical & positional search.
  6. **Custom Bot Lab** — Free basic sliders (Skill 1–10 + Handicaps); *Kingdom Pass* unlocks full fine-tuning & saved custom bots.

### 3.3 Capture Theatre & Animation System (`feature/animations`)
- **Non-Blocking State Machine:**
  - `IDLE` → `PIECE_SLIDING` (180ms spring) → `CAPTURE_THEATRE` (850ms–1200ms skippable on tap!) → `SETTLED` (captured piece hops into Resting Camp tray).
  - Tapping anywhere during a capture cutscene skips cleanly to `SETTLED` so fast players never feel stuck.
- **6×6 Capture Matchup Strategy (U/A Slapstick):**
  - **Tier 1 Signature Hero Animations (MVP):**
    1. **Rook (Elephant) vs. Any:** Charges forward with ground shake, trumpets, playfully squashes/flattens victim into a springy cartoon pancake with stars, `POOF!` dust cloud.
    2. **Knight (Horse) vs. Any:** Leaps in a high arc, lands with a cartoon `BOING!`, kicks up grass/dust as victim pops away like a cork.
    3. **Queen (Empress) vs. Any:** Twirls with golden sparkles, taps victim gently with royal scepter, turning them into harmless confetti/butterflies as they teleport to the Resting Camp.
    4. **Bishop (Camel/Wizard) vs. Any:** Slides smoothly, casts a colorful bubble/magic whirl that floats the captured piece off-board.
    5. **Pawn (Soldier) vs. Any:** Cheerful shield-bump (`BONK!`) that bounces the opponent piece cleanly off the square.
    6. **King (Lion) vs. Any:** Friendly royal roar / gentle paw-boop.
  - **Asset Pipeline:** Vector/Lottie JSON animations or layered sprite + Compose `Canvas` effects so APK size stays small (<35 MB) and scales crisply on S25 Ultra QHD+ displays and tablets alike.

### 3.4 "Cub Academy" Curriculum (`core/curriculum`)
6 progressive worlds, 6–8 bite-sized levels each (~40 handcrafted interactive levels):
1. **World 1 — The Tiny Soldiers (Pawns):** Moving 1 or 2 steps on 4×4 boards, diagonal captures, reaching the castle wall to promote!
2. **World 2 — The Friendly Elephants (Rooks):** Straight-line dashes, collecting stars, avoiding danger squares (*Visual Safety Coach intro*).
3. **World 3 — The Garden Sliders (Bishops):** Diagonal paths, light-square vs. dark-square helpers.
4. **World 4 — The Jumping Horses (Knights):** "Two steps + one turn!", hopping over wooden fences on 5×5 boards.
5. **World 5 — The Royal Family (Queen & King):** Queen's mega-moves, keeping the King safe, escaping "Check!", first Checkmates on 6×6 boards.
6. **World 6 — Secret Moves & Full Kingdom:** Castling ("King & Elephant's Cozy Swap"), En Passant ("Sneaky Side-Step"), and graduating to 8×8 Chess!

---

## 4. Kid-Safe UX, Play Store & Families Policy Compliance

Targeting 5-year-olds on Google Play triggers **Google Play's Families Policy** & **COPPA/GDPR-K** requirements. Designing for this from Day 1 prevents Play Store rejections:

1. **Zero Ads & Zero Third-Party Analytics SDKs:** Do not include AdMob, Firebase Analytics, Crashlytics (unless strictly configured without child-identifying data, or avoid altogether), or any third-party tracking SDKs.
2. **Parental Gate:** Required before *any* Google Play Billing IAP flow, external web link (Privacy Policy / Support), or Store screen:
   - Randomized kid-proof prompt (e.g., *"Parents only: What is 7 × 4?"* or *"Hold for 3 seconds while entering the numbers 4 - 9 - 2"*).
3. **Freemium Boundaries (Fair & Non-Predatory):**
   - **Free Forever:** All 6 educational worlds (so every 5-year-old can learn full chess), 8×8 Play vs. 3 starter bots, Pass-and-Play, and core capture animations.
   - **Kingdom Pass (One-Time IAP):** Unlocks extra Kingdom Board/Piece Themes, Bonus Capture Animation Packs, Advanced Bots (*Clever Badger*, *Wise Owl*), and unlimited saved Custom Bots.
   - Zero loot boxes, zero timers/energy bars, zero manipulative prompts.
4. **Data Safety & Privacy Policy:**
   - 100% local storage (no user accounts, no cloud PII, no microphone/camera permissions).
   - Host a clean static Privacy Policy page (e.g., GitHub Pages) declaring zero personal data collection.
5. **Release Engineering:**
   - Android App Bundle (`.aab`) with R8 minification + resource shrinking.
   - Play App Signing enabled; upload keystore kept strictly outside Git.
   - Store assets: Phone & 7"/10" Tablet screenshots, Feature Graphic (1024×500), short 30s gameplay video showcasing the Visual Safety Coach & Elephant Rook capture animation.

---

## 5. Phased Development Roadmap

| Phase | Milestone | Key Deliverables | Verification Gate |
| :--- | :--- | :--- | :--- |
| **Phase 0** | **Repo & Project Bootstrap** | Local Git repo (`chess-cub`), Android Compose project (`com.chesscub.app`) via `android create empty-activity`, Gradle module structure, verify build & launch on **Samsung S25 Ultra**. | `./gradlew assembleDebug` + app launches on `RZCY21Z1LRK`. |
| **Phase 1** | **Pure Chess Engine & Safety Coach Core** | `core/chess`: 4×4–8×8 board, legal move gen, FEN, special moves, `computeAttackMap`, `classifyMoveSafety`. | 100% pass on JUnit Perft & rule edge-case tests. |
| **Phase 2** | **Interactive Board & Kid-First UX** | `feature/board`: Responsive board, Tap-Tap + Drag-and-Drop, color+shape Safety Coach overlays, Undo/Hint, `SoundPool` + `TextToSpeech`. | Playable 2-player Pass-and-Play on S25 Ultra; `android layout` & `android screen` checks. |
| **Phase 3** | **Customizable AI & Bot Lab** | `core/ai` + `feature/bots`: Negamax/Alpha-Beta engine, 5 Animal Personas, Custom Opponent Lab sliders, Piece Handicaps. | Automated AI benchmark (<500ms at depth 4) + tactical sanity tests. |
| **Phase 4** | **Capture Theatre & Storybook Art** | Custom cartoon SVG/Vector/Lottie pieces, **Elephant Trample** & 6 piece-type capture animations, Resting Camp tray, animation mode toggles. | Smooth 60fps animation verification on S25 Ultra + toggle tests. |
| **Phase 5** | **Cub Academy Curriculum** | `core/curriculum` + `feature/academy`: 6 Worlds (~40 mini-board & full-board lessons), Cubby the Lion Cub mascot tips, star persistence (Room/DataStore). | Full playthrough verification of Worlds 1–6 & persistence across restarts. |
| **Phase 6** | **Billing, Families Compliance & Play Store** | Parental Gate, Google Play Billing (Kingdom Pass), tablet/foldable layouts, Accessibility/TalkBack pass, signed `.aab`, Store listing & internal test track. | Play Billing test track validation + Google Play Pre-launch report clean. |

---

## 6. Immediate Next Steps (Phase 0)

1. Authorize USB Debugging on the connected **Samsung Galaxy S25 Ultra** (`RZCY21Z1LRK`).
2. Scaffold the Kotlin + Jetpack Compose project inside `chess-cub` (`--name="Chess Cub: Animated Board" --application-id=com.chesscub.app`).
3. Configure Gradle packages (`core:chess`, `core:ai`, `feature:board`, etc.) and run our first build & deploy onto the S25 Ultra.
