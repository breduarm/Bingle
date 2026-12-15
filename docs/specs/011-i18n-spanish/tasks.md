# Tasks 011: Spanish language

Keep tasks small and ordered, so each can be checked off on its own. Tag each task with the acceptance criteria it serves. Mark tasks that can run in parallel with `[P]`.

## 11a: shared and Android
### Domain
- [x] Failing tests in `PatternCheckTest`: a custom name equal to a built-in name in the other language, ignoring case, is `TAKEN` (Q8)
- [x] `BuiltInPatternNameCatalog` and the taken names in `PatternCheck.of` (Q8)

### Checks
- [x] Add the `sharedUI` host-test dependencies (approved in the plan)
- [x] `TranslationCompletenessTest` (Compose half): every key in `values/` has a non-empty value in `values-es/`, no extra keys, the same placeholders, plurals have `one` and `other`, and the built-in pattern names equal `BuiltInPatternNameCatalog` (AC-6, AC-13, AC-18, AC-19). It fails first.

### Texts
- [x] `sharedUI/.../composeResources/values-es/strings.xml`: every key in neutral Latin American Spanish, with the spec's terms and "tú" (AC-5, AC-7, AC-8, AC-13)
- [x] `androidApp/src/main/res/values-es/strings.xml`: `app_name` = Binguerito (AC-11)
- [x] `docs/references/i18n/strings-es-review.csv`: every key on both platforms, where it's shown, English, Spanish, and a "Client correction" column (AC-20)

### Android UI
- [x] Manual pass in es-MX on a 360dp emulator (API 34, as the owner decided): every screen and dialog, portrait and landscape, at font scales 1.0, 1.3 and 2.0. Fixed the Play strip, dialog scrolling and Pattern names; top bars and the FREE cell at 2.0 deferred (tech debt #14) (AC-15 to AC-17, AC-16a)
- [x] Manual: language changed in the background on Play (screen and Calls kept), in the Card editor (typed cell kept) and with the leave dialog open (dialog kept, new language) (AC-4); es-ES, es-US and es-MX are Spanish (AC-1); fr-FR is English; pt-BR with es-MX second is English (AC-2, AC-3; tech debt #15)

### Wrap-up 11a
- [x] Docs: `GLOSSARY.md` pointer to the Spanish terms, `standards/compose.md` (every new key needs `values-es`), exec plan
- [x] `/verify` passes; PR #41
- [x] Owner: manual check on an API 26 device or emulator, passed (AC-15)

## 11b: iOS
- [x] `TranslationCompletenessTest` (iOS half): every `Localizable.xcstrings` key has a non-empty, `translated` `es` value, including every plural variation, with the same placeholders; `InfoPlist.xcstrings` has `es`. It fails first (AC-13, AC-18, AC-19).
- [x] `project.pbxproj`: `es` in `knownRegions` (approved; committed alone, the owner's uncommitted Xcode changes left out)
- [x] `Localizable.xcstrings`: `es` for every key, from the review CSV (AC-5, AC-7, AC-8, AC-13)
- [x] `InfoPlist.xcstrings`: `CFBundleDisplayName` Bingle / Binguerito; `INFOPLIST_KEY_CFBundleDisplayName` in `Config.xcconfig` (AC-11)
- [x] Manual pass in es-419 on the iPhone 16e simulator: every main screen, Bingo!, finish, History, Settings, Pattern list and editor ("Blackout" refused), at Large, XXXL and AX5; es-ES Spanish, fr-FR English. Fixed: the Play strip (falls back to two rows, text capped at XXXL so the board keeps its space) and the Pattern editor's "Borrar" button. Landscape not checked on iOS (no way to rotate the simulator from the command line): owner to check by hand. AC-4: iOS restarts the app on a language change (AC-4 accepts this) (AC-15 to AC-17, AC-16a)
- [x] Docs: `standards/swift.md`, `ARCHITECTURE.md` (languages)
- [x] `/verify` passes; PR (#42)
- [x] Owner: iOS manual checks by hand, landscape included, passed (AC-15)

## 11c: client corrections and close-out
- [x] Client review: no corrections (owner, 2026-12-15). Card = "cartón" confirmed; the term table is final (AC-20)
- [x] Re-check the screens whose text changed: none changed (AC-15)
- [x] `/verify` passes
- [x] Spec `Status: Done`, exec plan to `completed/`, specs index
