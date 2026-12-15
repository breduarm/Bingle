# Plan 011: Spanish language

- **Status:** Approved
- **Spec:** [spec.md](spec.md)

## Approach
Almost every text is already a key: Compose reads `sharedUI/.../composeResources/values/strings.xml` (210 keys, 12 plurals), and SwiftUI reads `iosApp/iosApp/Localizable.xcstrings` (206 keys, 12 plural variations, source language `en`). Both platforms already pick the device's language and fall back to the default. So the main work is to add a Spanish version of every key: `values-es/strings.xml` for Compose and an `es` localization in the String Catalog. A bare `es` covers every Spanish region (AC-1), and every other language falls back to English (AC-2, AC-3). Dates already use the device locale on both platforms (`DateTimeFormatter.ofLocalizedDate` / `Date.formatted`), so AC-12 needs no code. On top of the texts there are four smaller pieces:
1. **App name (AC-11):** Android gets `values-es/strings.xml` with `app_name` = Binguerito in `androidApp`. iOS gets `InfoPlist.xcstrings` with `CFBundleDisplayName`.
2. **Pattern name clashes (Q8):** the custom-name check also refuses a built-in name in *any* supported language, not only the current one.
3. **Completeness check (AC-18, AC-19):** a JVM host test fails the build when a key has no Spanish version on either platform, or its placeholders differ.
4. **Client review (AC-20):** a spreadsheet (CSV) of every text: key, where it appears, English, Spanish, and an empty column for the client's correction.

Three PRs, each one leaving the app working:
- **11a, shared and Android:** the Q8 rule, the completeness test (Android half), the Compose Spanish texts, the Android app name, the review spreadsheet for every key on both platforms, and Android layout fixes.
- **11b, iOS:** the Spanish in the String Catalog, `InfoPlist.xcstrings`, `es` in `knownRegions`, the iOS half of the completeness test, and iOS layout fixes.
- **11c, client corrections and close-out:** apply the client's corrections from the spreadsheet on both platforms, record the final terms, and close the spec.

## Modules touched
| Module | Change | PR |
|---|---|---|
| `feature/patterns` | `BuiltInPatternNameCatalog`: the built-in names in every supported language. `PatternCheck.of` adds them to the taken names. | 11a |
| `sharedUI` | `composeResources/values-es/strings.xml` (new). Host test `TranslationCompletenessTest` (new; its first test-only dependency, see below). Layout fixes where Spanish doesn't fit. | 11a, 11b (test), 11c |
| `androidApp` | `res/values-es/strings.xml` with `app_name` | 11a |
| `iosApp` | `Localizable.xcstrings` gets `es`. `InfoPlist.xcstrings` (new; the folder is a synchronized group, so no file reference in pbxproj). `Config.xcconfig` gets `INFOPLIST_KEY_CFBundleDisplayName = Bingle`. `project.pbxproj`: `es` added to `knownRegions` (approved in the spec). Layout fixes. | 11b, 11c |
| `docs` | `GLOSSARY.md` (pointer to the Spanish terms), `ARCHITECTURE.md` (languages), `standards/compose.md` and `swift.md` (every new key needs Spanish), `docs/references/i18n/strings-es-review.csv` (new) | 11a–11c |

## Domain model & interfaces
```kotlin
// feature/patterns/domain
/** The built-in Patterns' names in every language the app ships (spec 011 Q8). Kept equal to the string files by TranslationCompletenessTest. */
object BuiltInPatternNameCatalog {
    val all: List<String>   // English then Spanish: "Single line", "Four corners", "X", "Blackout", "Línea", "Cuatro esquinas", "X", "Tabla llena"
}

// PatternCheck.of(...) — unchanged signature; taken names become:
//   builtInNames (as shown, from the platform) + BuiltInPatternNameCatalog.all + other custom names
```
No other domain change. No ViewModel, use case or state changes.

## Data
None. No entity, DAO or migration change. Stored data stays language-free: built-in Patterns are stored by id and named at display time, so Games finished before a language change show the new language (AC-6).

## UI
- **Android (`sharedUI`, `androidApp`):** no new screens. Only text files change, plus layout fixes found in the manual pass at the smallest size, in landscape and at the largest font scales (AC-15 to AC-17).
- **iOS (`iosApp`):** the same; no new views.

## Test strategy
| AC | Test |
|---|---|
| AC-1, AC-2, AC-3 | Platform resource lookup, no code of ours. Manual: Android emulator in es-MX, es-ES, es-US, fr-FR, and pt-BR with es second; iOS simulator in es-419, es-ES and fr-FR. |
| AC-4 | Manual: change the language in the background on Play mid-game, in the Card editor with typed cells, and in an open dialog. |
| AC-5, AC-7 | `TranslationCompletenessTest.\`every Compose key has Spanish\`` and `\`every String Catalog key has Spanish\`` (AC-5 needs every text to be a key, which is true today; the review of the PR diff checks new literals). Manual pass on each screen. |
| AC-6 | `TranslationCompletenessTest.\`built-in pattern names match the catalog\``. Manual: Finished game from before the switch. |
| AC-8 | Review of the spreadsheet: "tú" forms and neutral wording. Client review (AC-20). |
| AC-9, AC-10 | No code: user text and calls (`play_call`) keep their values. Manual: a nickname and a custom Pattern name are unchanged in Spanish; "B-7" in the removed-call message. |
| AC-11 | Manual: home screen name on both platforms in es and en. |
| AC-12, AC-14 | Platform formatters already use the device locale. Manual: the dates on Home, Game detail and History in es. |
| AC-13 | `TranslationCompletenessTest.\`every Spanish plural has one and other\``. Manual: counts 0, 1 and 3 for cards, calls and the delete prompts. |
| AC-15, AC-16, AC-16a, AC-17 | Manual layout pass: iPhone 16e simulator and a 360dp Android emulator on API 26, portrait and landscape, largest standard and accessibility font sizes. Screenshots go in the PR. |
| AC-18 | `TranslationCompletenessTest`: every key has a non-empty Spanish version (both platforms); no Spanish-only keys. |
| AC-19 | `TranslationCompletenessTest.\`placeholders match\``: same `%1$s`/`%d` (Compose) and `%@`/`%d`/`%lld` (catalog) in English and Spanish, for every key and plural form. |
| AC-20 | `docs/references/i18n/strings-es-review.csv`, sent to the client. 11c applies their corrections. |
| AC-21 | No network code involved. |
| Q8 | `PatternCheckTest.\`a custom name matching a built-in in another language is taken\`` (English UI, "Tabla llena"; Spanish UI, "Blackout"; ignoring case). |

## Risks & open questions
- **The completeness test reads files from other modules.** It lives in `sharedUI`'s Android host tests and reads `values/`, `values-es/` and `iosApp/iosApp/Localizable.xcstrings` and `InfoPlist.xcstrings` by path from the project root. It runs in `./gradlew build` and `allTests`. The alternative was a Gradle check task in `build-logic`; a test is easier to read and to run on its own.
- **Q8 names are duplicated** in `BuiltInPatternNameCatalog` and the string files. The completeness test checks they stay equal, so a change to one without the other fails the build. Compose resources has no public API to read another locale's strings, which is why the names can't come from the files at runtime on Android.
- **Longer Spanish text** may need layout changes on the tightest screens: the Pattern chips, the Play strip, the Card editor's tag line and the delete prompts. Fixes stay small (wrapping, scrolling, `maxLines` with the full text in the accessibility label). Anything bigger, I stop and ask.
- **AC-4 on iOS:** iOS ends the app when the language changes. It reopens on Home, as after any background restart today. The spec accepts this ("as after any background restart").
- **The uncommitted `project.pbxproj` changes in the working copy** (Xcode renamed groups and added a `Configuration` synchronized group) are not ours. 11b only adds `es` to `knownRegions`, and that edit should land on a clean file. Owner to say: keep, commit separately, or discard them.
- **Client corrections (11c)** may change the glossary terms, for example "tabla" for Card. 11c then updates the strings, the catalog and the Q8 names together.

## New dependencies / ADRs
- **`sharedUI` gets a host-test dependency on `kotlin-test`/JUnit** (already in the version catalog and used by every feature module). It's needed for `TranslationCompletenessTest`, since `sharedUI` has no tests today. No new library and no version change.
- **No ADR.** We use the platforms' standard localization (Compose resources qualifiers and String Catalogs), as `compose.md` and `swift.md` already require.
- **Stop-and-ask, already approved in the spec:** `es` in `knownRegions` in `project.pbxproj`.
