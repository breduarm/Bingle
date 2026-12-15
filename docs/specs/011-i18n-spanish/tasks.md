# Tasks 011: Spanish language

Keep tasks small and ordered, so each can be checked off on its own. Tag each task with the acceptance criteria it serves. Mark tasks that can run in parallel with `[P]`.

## 11a: shared and Android
### Domain
- [ ] Failing tests in `PatternCheckTest`: a custom name equal to a built-in name in the other language, ignoring case, is `TAKEN` (Q8)
- [ ] `BuiltInPatternNameCatalog` and the taken names in `PatternCheck.of` (Q8)

### Checks
- [ ] Add the `sharedUI` host-test dependencies (approved in the plan)
- [ ] `TranslationCompletenessTest` (Compose half): every key in `values/` has a non-empty value in `values-es/`, no extra keys, the same placeholders, plurals have `one` and `other`, and the built-in pattern names equal `BuiltInPatternNameCatalog` (AC-6, AC-13, AC-18, AC-19). It fails first.

### Texts
- [ ] `sharedUI/.../composeResources/values-es/strings.xml`: every key in neutral Latin American Spanish, with the spec's terms and "tú" (AC-5, AC-7, AC-8, AC-13)
- [ ] `androidApp/src/main/res/values-es/strings.xml`: `app_name` = Binguerito (AC-11)
- [ ] `docs/references/i18n/strings-es-review.csv`: every key on both platforms, where it's shown, English, Spanish, and a "Client correction" column (AC-20)

### Android UI
- [ ] Manual pass in es-MX on a 360dp emulator on API 26: every screen and dialog, portrait and landscape, at the default, the largest standard and the largest accessibility font scale; fix what doesn't fit (AC-15 to AC-17, AC-16a)
- [ ] Manual: language changed in the background on Play, in the Card editor, and in a dialog (AC-4); fr-FR and pt-BR stay English (AC-2, AC-3)

### Wrap-up 11a
- [ ] Docs: `GLOSSARY.md` Spanish column, `standards/compose.md` (every new key needs `values-es`), exec plan
- [ ] `/verify` passes; PR with Android screenshots in Spanish

## 11b: iOS
- [ ] `TranslationCompletenessTest` (iOS half): every `Localizable.xcstrings` key has a non-empty, `translated` `es` value, including every plural variation, with the same placeholders; `InfoPlist.xcstrings` has `es`. It fails first (AC-13, AC-18, AC-19).
- [ ] `project.pbxproj`: `es` in `knownRegions` (approved)
- [ ] `Localizable.xcstrings`: `es` for every key (AC-5, AC-7, AC-8, AC-13)
- [ ] `InfoPlist.xcstrings`: `CFBundleDisplayName` Bingle / Binguerito; `INFOPLIST_KEY_CFBundleDisplayName` in `Config.xcconfig` (AC-11)
- [ ] Manual pass in es-419 on the iPhone 16e simulator, with the same checks as Android, including the AX font sizes; fix what doesn't fit (AC-4, AC-15 to AC-17, AC-16a)
- [ ] Docs: `standards/swift.md`, `ARCHITECTURE.md` (languages); `/verify` passes; PR with iOS screenshots

## 11c: client corrections and close-out
- [ ] Apply the client's corrections from the spreadsheet to both platforms and to `BuiltInPatternNameCatalog`; update the spec's term table and `GLOSSARY.md` (AC-20)
- [ ] Re-check the screens whose text changed (AC-15)
- [ ] `/verify` passes
- [ ] Spec `Status: Done`, exec plan to `completed/`, specs index
