# Plan 001: Games

- **Status:** Approved
- **Spec:** [spec.md](spec.md)

## Approach
Spec 001 is the first feature with real code, so it lands in two steps:

0. **Prerequisite: code skeleton** (`chore/code-skeleton`, its own PR). This pays back [tech-debt #1](../../exec-plans/tech-debt-tracker.md) as [ADR-0002](../../adr/0002-modularization-core-feature.md) requires: `build-logic` convention plugins, `core/common`, `core/model`, `core/database`, `core/testing`, Koin startup on both platforms, SKIE, and `sharedLogic` as the `Shared` umbrella framework. It contains no feature behavior.
1. **Feature 001** (`feat/001-games`). A new `feature/games` module holds the domain (nickname validation, create/observe use cases), data (a Room-backed repository) and three shared ViewModels (Home, Create game, Game detail). Android renders them in `sharedUI` with Compose, and iOS in `iosApp/Features/Games` with SwiftUI. Everything is on-device. No network module exists or is used.

## Modules touched
| Module | Change | Step |
|---|---|---|
| `build-logic/convention` | new: `bingle.kmp.library`, `bingle.kmp.feature`, `bingle.compose.library` | 0 |
| `core/common` | new: `AppResult`/`AppError`, `DispatcherProvider`, `IdGenerator`, `graphemeLength()` | 0 (grapheme in 1) |
| `core/model` | new; `Game`, `GameId` added in step 1 | 0 / 1 |
| `core/database` | new: Room KMP + bundled SQLite wired in step 0; `BingleDatabase`, platform builders, `GameEntity` + `GameDao` in step 1 (Room rejects a database with no entities; see exec plan) | 0 / 1 |
| `core/testing` | new: `TestDispatcherProvider`, `FakeClock`, `FakeIdGenerator` | 0 |
| `feature/games` | new | 1 |
| `sharedLogic` | becomes the umbrella: depends on and `export`s core + features, `initKoin()`, iOS ViewModel factory, SKIE; framework renamed `SharedLogic` → `Shared` | 0 / 1 |
| `sharedUI` | template `App()` replaced by app navigation + minimal `ui/designsystem` theme; `ui/games/*` screens | 0 / 1 |
| `androidApp` | `BingleApplication` starts Koin (manifest `android:name`) | 0 |
| `iosApp` | `iOSApp.swift` starts Koin; `import Shared`; `Navigation/`, `Features/Games/` | 0 / 1 |

Removing the template code (`Greeting`, `GreetingUtil`, `Platform*`, `ContentView.swift`, and the template tests) needs approval, because this task did not create those files. It happens in step 0.

The Xcode project uses a file-system-synchronized group, so new Swift files are picked up **without editing `project.pbxproj`**. The framework rename changes only the Gradle `baseName` and the Swift `import`s. If a build shows the `.pbxproj` must change after all, I stop and ask.

## Domain model & interfaces
```kotlin
// core/model
@JvmInline value class GameId(val value: String)
data class Game(
    val id: GameId,
    val nickname: String,        // trimmed, 1..40 graphemes
    val date: LocalDate,         // calendar date, no time zone
    val createdAt: Instant,      // tie-break for AC-3
)

// core/common
expect fun String.graphemeLength(): Int   // user-visible characters; trivial platform value
interface IdGenerator { fun newId(): String }   // default: kotlin.uuid.Uuid.random()

// feature/games/domain
sealed interface NicknameError { data object Blank : NicknameError; data object TooLong : NicknameError }
object Nickname { const val MAX_LENGTH = 40; fun validate(raw: String): Result<String> /* trimmed or NicknameError */ }

interface GameRepository {
    fun observeActiveGames(): Flow<List<Game>>   // date DESC, createdAt DESC
    fun observeGame(id: GameId): Flow<Game?>
    suspend fun create(nickname: String, date: LocalDate): AppResult<GameId>
}
class CreateGameUseCase(repo, clock)    { suspend operator fun invoke(rawNickname: String, date: LocalDate): AppResult<GameId> }
class ObserveActiveGamesUseCase(repo)   { operator fun invoke(): Flow<List<Game>> }
class ObserveGameUseCase(repo)          { operator fun invoke(id: GameId): Flow<Game?> }
class TodayProvider(clock, timeZone)    { fun today(): LocalDate }   // AC-8: device's current time zone

// feature/games/presentation
HomeViewModel        → StateFlow<HomeUiState>        // Loading | Empty | Content(rows)
CreateGameViewModel  → StateFlow<CreateGameUiState>  // date, nickname, error: NicknameError?|SaveFailed, isSaving
                       effects: Flow<CreateGameEffect> // NavigateToDetail(gameId: String), Close
GameDetailViewModel(id) → StateFlow<GameDetailUiState> // Loading | Content(nickname, date) | NotFound
Events: HomeEvent, CreateGameEvent (NicknameChanged, DateChanged, Confirm, Cancel), GameDetailEvent
```
**As built in step 1a** (signature-level changes, behavior unchanged; see the exec plan):
- `GameRepository.create(game: Game): AppResult<Unit>`. `CreateGameUseCase(repo, idGenerator, clock)` builds the `Game` (ID and `createdAt`), so the domain stays testable with fakes.
- `CreateGameUseCase` returns `CreateGameResult` (`Created(id)`, `InvalidNickname(error)`, `Failed(error)`), not `AppResult<GameId>`, because a nickname error is not an `AppError`.
- `Nickname.validate` returns `NicknameValidation` (`Valid(trimmed)`, `Invalid(error)`) instead of `Result`.
- No `HomeEvent` or `GameDetailEvent`: those screens have only navigation, which the app layer wires.
- `CreateGameUiState` also carries `nicknameLength` and `maxNicknameLength` for a live counter, so the UI never counts characters itself.
- `HomeUiState.Error` and `GameDetailUiState.Error` cover a failed database read, so it can't crash the app.
- Cancel is ignored while a save is in progress: the save can't be taken back, and it ends by navigating to Game detail (AC-14).
- Domain and data types are `internal`, and the ViewModels have `internal` constructors, so Swift sees only the ViewModels and their UI types.
- The iOS database lives in Application Support, not Documents.

The rules sit in the domain: trimming, the 40-grapheme limit, the blank check and ordering. In the ViewModel, `Confirm` is ignored while `isSaving` is true (AC-15). A failed save keeps the input and sets `SaveFailed`.

## Data
- `GameEntity(id TEXT PK, nickname TEXT, date TEXT ISO-8601, createdAtEpochMs INTEGER, finishedAtEpochMs INTEGER NULL)`.
- `GameDao`: `observeActive()` (`WHERE finishedAtEpochMs IS NULL ORDER BY date DESC, createdAtEpochMs DESC`), `observeById(id)`, `insert(entity)`.
- This is **schema version 1**, the first schema and not a migration. It is exported to `core/database/schemas/` and committed.
- `finishedAtEpochMs` is included now, unused by 001, so spec 004 doesn't need a migration (see Risks).
- `DefaultGameRepository` maps entity ↔ model and wraps DAO exceptions into `AppError.Storage`.

## UI
- **Android (`sharedUI`):**
  - Screens: `ui/games/HomeScreen.kt`, `CreateGameScreen.kt` and `GameDetailScreen.kt`, each split into a Route and a stateless Screen, with previews for the empty, content, loading and error states.
  - Navigation: routes `Home`, `CreateGame` and `GameDetail(id)` are wired in `ui/navigation/BingleNavHost.kt`. Features expose their screens, and the app layer navigates.
  - Create game uses the Material 3 `DatePicker` with no min or max.
  - Dates are formatted with `java.time`'s `DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)`, which needs minSdk 26 (raised in step 1a; see the exec plan).
  - Strings live in `composeResources`.
- **iOS (`iosApp/iosApp`):**
  - Files: `Navigation/AppNavigation.swift` (a `NavigationStack`), plus `Features/Games/HomeView.swift` + `HomeModel.swift`, `CreateGameView.swift` + `CreateGameModel.swift` and `GameDetailView.swift` + `GameDetailModel.swift`.
  - Each `@Observable` model collects `uiState` through SKIE, forwards `onEvent`, and calls `clear()` when it goes away.
  - Create game uses a SwiftUI `DatePicker`, and dates use `Date.formatted(date: .abbreviated, time: .omitted)`.
  - Strings live in `Localizable.xcstrings`.
- Neither platform shows History, Settings, Add card or Play (AC-5, AC-18).

**As built in step 1b:**
- **String IDs at the UI boundary.** A Kotlin value class (`GameId`) reaches Swift as an opaque `id`, so the UI-facing types carry plain Strings: `HomeUiState.Content(games: List<GameRow>)` with `GameRow(id: String, nickname, date)`, and `CreateGameEffect.NavigateToDetail(gameId: String)`. The domain keeps `GameId`.
- `CreateGameUiState.isNicknameOverLimit` drives the counter's error color, so neither UI compares against the limit.
- **No icons:** material-icons isn't a dependency. Buttons are text, and Android's Game detail has no Up button, so the system back gesture or button returns to Home.
- **Android:**
  - `BackHandler` (from `activity-compose`, now declared on `sharedUI`) swallows back while a save is in progress (AC-14).
  - Navigation ignores taps while Home is leaving, and Close pops only Create game, so a double tap can't corrupt the back stack.
  - The date picker's year range is 1–9999. Material's default stops at 2100. 9999 is the last year that sorts correctly as an ISO string.
  - Spacing tokens live in `ui/designsystem/BingleSpacing`.
- **iOS:**
  - Create game is a **sheet**. Swiping down cancels, except while a save is in progress (`interactiveDismissDisabled`). On success the sheet closes, then Game detail is pushed, so back returns to Home.
  - `DesignSystem/LocalDate+Foundation.swift` converts `LocalDate` and `Date` with a Gregorian calendar in the device time zone. `Calendar.current` would shift the year on Buddhist or Japanese calendars.
  - Each screen has a stateless `…Content` view for previews.

## Test strategy
| AC | Test |
|---|---|
| AC-1 | `HomeViewModelTest.\`emits Empty when there are no games\`` |
| AC-2 | `HomeViewModelTest.\`emits one row per game with nickname and date\`` |
| AC-3 | `GameDaoTest.\`orders active games by date desc then createdAt desc\``; `HomeViewModelTest.\`keeps repository order\`` |
| AC-4 | Manual (both platforms): Create action visible in empty and content states |
| AC-5 | Manual: no History/Settings entry point on Home |
| AC-6 | `GameDaoTest.\`games survive closing and reopening the database file\`` |
| AC-7 | Structural: `feature/games` and `core/*` have no network dependency (code review now, Konsist later); manual airplane-mode run |
| AC-8 | `CreateGameViewModelTest.\`starts with today in the device time zone and empty nickname\``; `TodayProviderTest.\`uses the device time zone not UTC near midnight\`` |
| AC-9 | `CreateGameUseCaseTest.\`accepts past and future dates\``; manual: locale-formatted date on both platforms |
| AC-10 | `CreateGameUseCaseTest.\`saves trimmed nickname and date\``; `CreateGameViewModelTest.\`navigates to detail of the new game on success\`` |
| AC-11 | `NicknameTest.\`rejects empty\``, `` `rejects whitespace only` ``; `CreateGameViewModelTest.\`shows required error and saves nothing\`` |
| AC-12 | `NicknameTest.\`trims leading and trailing whitespace\`` |
| AC-13 | `CreateGameUseCaseTest.\`saves duplicate nickname and date as separate games\`` |
| AC-14 | `CreateGameViewModelTest.\`cancel saves nothing and closes\``, `` `cancel while saving is ignored and the save still navigates` ``; manual back gesture/button |
| AC-15 | `CreateGameViewModelTest.\`double confirm saves exactly one game\``, `` `confirm after a successful save creates nothing more` `` |
| AC-16 | `GameDetailViewModelTest.\`shows nickname and date of the game\`` |
| AC-17 | Manual: back returns to Home with same order |
| AC-18 | `GameDetailViewModelTest.\`a newly created game opens with only its header\``; manual: no Add card / Play |
| AC-19 | `NicknameTest.\`accepts exactly 40 characters\``, `` `rejects 41 characters` ``, `` `counts emoji and accented letters as one character` ``; `GraphemeLengthTest` (common, runs on Android host **and** iOS simulator: same counts for ZWJ emoji, flags, combining accents) |
| Edge: save failure | `CreateGameViewModelTest.\`keeps input and shows error when save fails\`` |

- All domain, ViewModel and DAO tests are in `commonTest`, so they run on both platforms. Domain tests are written first.
- ViewModels use `runTest`, Turbine, a `TestDispatcherProvider` and fakes (`FakeGameRepository`, `FakeClock`, `FakeIdGenerator`).
- Koin: `GamesModuleTest` resolves every ViewModel from `gamesModule`, and `AppModulesTest` resolves them from the production `appModules` with only the DAO replaced. Both run on both platforms; Koin's `verify()` is JVM-only.
- UI-only criteria are checked by hand on the emulator and simulator, and the checklist goes in the PR. Compose and XCUITest automation is deferred.

## Risks & open questions
- **Grapheme counting (AC-19).**
  - Android and the JVM use `java.text.BreakIterator.getCharacterInstance()`. iOS uses `NSString` composed-character enumeration.
  - The JDK added extended-grapheme (emoji ZWJ) support only in JDK 20. If host tests run on an older JDK, or Android's ICU disagrees with Apple, `GraphemeLengthTest` will fail on one platform.
  - Fallback if that happens: use `android.icu.text.BreakIterator` on device with Robolectric on the host. I'd ask you before changing approach.
- **Room tests on the Android host need a `Context`.** The DAO tests in `commonTest` need Robolectric on `androidHostTest` (a new test dependency) or have to run only as device tests. I recommend Robolectric, so the "every commonTest runs on both platforms" rule holds.
- **`finishedAtEpochMs` now vs. a migration later.** Adding it in schema v1 is slightly ahead of spec 004, but it saves a migration, and migrations need your approval. The alternative is a minimal v1 now and a 1→2 migration in 004.
- **PR size.** Step 1 is likely to go over about 400 lines. I propose two PRs: **1a** shared code + tests (`feature/games`, `core/*` additions, umbrella exports), then **1b** the Android and iOS screens.
- **CI, ktlint and Konsist** (tech-debt #2 and #3 are due "with #1"). I suggest a separate follow-up chore after the skeleton, to keep the skeleton PR reviewable. I'll update the tracker's "Pay back when" to say so.
- **Version compatibility.** Every library must work with Kotlin 2.4.21, AGP 9.1.1 and CMP 1.12.2, and SKIE is the most sensitive. Versions are checked when the skeleton is built and listed in that PR. If SKIE doesn't support Kotlin 2.4.21 yet, I stop and ask.

## New dependencies / ADRs
These need your approval before step 0 starts. Versions will be the latest stable compatible with the toolchain above.

| Dependency | Where | Why |
|---|---|---|
| `kotlinx-coroutines-core`, `kotlinx-coroutines-test` | core/common, tests | Flows, dispatchers, `runTest` |
| `kotlinx-datetime` | core/model | `LocalDate` (architecture rules already allow it) |
| Room KMP (`room-runtime`, `room-compiler`, Room Gradle plugin), `androidx.sqlite:sqlite-bundled`, KSP plugin | core/database | [ADR-0004](../../adr/0004-room-kmp-local-db.md) |
| Koin (`koin-core`, `koin-compose-viewmodel`, `koin-android`, `koin-test`) | all modules | [ADR-0003](../../adr/0003-koin-for-di.md) |
| `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel` (common, same version family as today) | feature/* | shared ViewModels |
| SKIE Gradle plugin | sharedLogic | [ADR-0005](../../adr/0005-skie-for-swift-interop.md) |
| `org.jetbrains.androidx.navigation:navigation-compose` + `kotlinx-serialization` plugin/json | sharedUI | type-safe Android navigation |
| Turbine | tests | Flow assertions (named in testing standards) |
| Robolectric | androidHostTest (core/database) | Room in-memory/file DB on JVM host |

**ADR status changes:** ADR-0003 (Koin), ADR-0004 (Room) and ADR-0005 (SKIE) are still *Proposed*. Building on them means marking them *Accepted*.

**New ADR:** Android navigation with Compose Navigation type-safe routes. The number is the next free one after 0007, which is reserved for auth.
