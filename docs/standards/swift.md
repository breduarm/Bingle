# Swift / SwiftUI Standards

The iOS app is a **thin native UI** over the shared Kotlin ViewModels ([ADR-0001](../adr/0001-native-swiftui-shared-logic.md)). Swift code renders state and forwards events. It never re-implements business rules.

## Structure
```
iosApp/iosApp/
├── iOSApp.swift            # app entry; starts Koin from the Shared framework
├── DesignSystem/           # colors, typography, reusable components
├── Navigation/             # NavigationStack + routes
└── Features/<Feature>/     # <Screen>View.swift, <Screen>Model.swift (observable wrapper)
```

## Rules
- Target the minimum iOS version set in the Xcode project. Use the Observation framework (`@Observable`) for view models where it is available.
- Follow this pattern for each shared ViewModel (once SKIE lands, [ADR-0005](../adr/0005-skie-for-swift-interop.md)):
  - An `@Observable` Swift wrapper owns the Kotlin ViewModel.
  - It collects `uiState` (an `AsyncSequence` via SKIE) in a `.task {}`.
  - It forwards user actions via `viewModel.onEvent(...)`.
  - It calls `clear()` on the ViewModel when it goes away.
  - **As built (spec 001):**
    - Each `@MainActor @Observable` model owns one umbrella store (e.g. `GamesViewModelStore`), gets its ViewModel from it, and calls `store.clear()` in `deinit`.
    - State and effects are collected in **separate** `.task {}` modifiers: one for `uiState`, one for `effects`.
    - Exception (spec 013): when a screen pushed over this one is drawn from this model's state, `.task` is not enough, because SwiftUI cancels it when the screen under the push disappears. `PlayModel.startObserving()` collects `uiState` in a `Task` the model owns for its lifetime (weak `self`, cancelled in `deinit`), started from `.onAppear`. Card detail is pushed over Play this way.
    - Each screen splits into a `…View`, which owns the model, and a stateless `…Content(state:…)` view, which the `#Preview`s use.
    - IDs cross into Swift as `String`. Kotlin value classes arrive as opaque `id`.
    - `LocalDate` ↔ `Date` conversions use a Gregorian calendar in the device time zone, never `Calendar.current`.
- Use `switch` over SKIE-generated enums (`onEnum(of:)`) for sealed states. Make the switch exhaustive, with no `default`.
- Views are small and preview-able: give each `View` a `#Preview` with fake state.
- Strings go in a String Catalog (`Localizable.xcstrings`), with no hard-coded user-facing text. Support Dynamic Type and Dark Mode.
- Every new key needs a translated `es` entry, with the same placeholders, and a plural needs `one` and `other` (spec 011). `TranslationCompletenessTest` fails `./gradlew build` and `allTests` otherwise; Xcode alone won't show it. Spanish's `many` plural falls back to `other`, which is enough for the app's counts.
- Style: Swift API Design Guidelines, 4-space indentation, `final class` by default.

## Xcode project
- Do not hand-edit `project.pbxproj` without asking (see [stop-and-ask rules](../workflow/agentic-workflow.md#stop-and-ask-rules)). Adding a new Swift file through Xcode is the safe path. If an agent must add files, it says so in the PR.
- The Gradle build phase `:sharedLogic:embedAndSignAppleFrameworkForXcode` must stay in place.
