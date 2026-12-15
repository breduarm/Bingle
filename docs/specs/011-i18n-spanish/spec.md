# Spec 011: Spanish language

- **Status:** In progress
- **Owner:** <human>
- **Related:** specs [001](../001-games/spec.md) to [010](../010-play-board/spec.md) (every screen and message they define), [bingo rules](../../references/bingo-rules-us-75.md) (Calls, built-in Patterns, FREE), [glossary](../../GLOSSARY.md), [PRINCIPLES](../../PRINCIPLES.md) 1, 2 and 4
- **Source:** client requirement, decisions approved by the owner on 2026-12-15

## Problem
Many of the client's players use their phones in Spanish, and today every word in Bingle is English. At a loud, fast table, a player reading a second language is slower and more likely to miss a message ("not on any card", "Bingo!", a delete warning). The client wants Bingle to speak Spanish to anyone whose phone is set to Spanish, with no setting to look for.

## Goals
- Show all app text in Spanish when the device language is any Spanish variant, and in English otherwise.
- One neutral Latin American Spanish for every Spanish locale, reviewed by the client before release.
- The same coverage on Android and iOS: every screen, message and accessibility label.
- Dates, times and counts read naturally in each language.
- Layouts that still fit with longer Spanish text.
- No missing translation reaches a release.

## Non-goals (out of scope)
- An in-app language picker. The app follows the device.
- Any language other than English and Spanish, and right-to-left layouts.
- Regional Spanish variants (Spain, Mexico, Argentina…): one Spanish for all.
- Translating anything the user typed: Game nicknames, custom Pattern names, Card numbers.
- Translating the B-I-N-G-O letters, Calls such as "B 12", or numbers.
- Translating `docs/` or the Play Store and App Store listings (Q4: a separate task).

## User stories
1. As a player whose phone is in Spanish, I want Bingle in Spanish, so that I read every message at a glance.
2. As a player whose phone is in any other language, I want Bingle in English, as today.
3. As the client, I want to review the Spanish before release, so that it uses words my players know.

## Spanish terms for the domain
The glossary terms map to these Spanish words in the UI. Rows marked **Owner** were decided by the owner on 2026-12-15. The rest are proposals that the client confirms in the review spreadsheet (AC-20).

| English (glossary) | Spanish in the UI | Note |
|---|---|---|
| Game | partida | Already noted in the glossary. Client to confirm ("juego" is the alternative). |
| Card | cartón (pl. cartones) | Client to confirm. Blackout is "Tabla llena", so ask whether the players call a Card "tabla". |
| Sheet | hoja | Not shown in the UI until spec 006. Client to confirm. |
| Cell | casilla | Client to confirm. |
| FREE | LIBRE | **Owner** |
| Pattern | modo de juego (pl. modos de juego) | **Owner**. The Pattern library is titled "Modos de juego". |
| Call (noun) / call (verb) | número cantado / cantar | Client to confirm ("bola" is the alternative). |
| Mark | marcar | Client to confirm. |
| Bingo / Bingo! | bingo / ¡Bingo! | |
| Draft | borrador | Client to confirm. |
| Card editor | editor de cartón | Client to confirm. |
| Built-in Patterns: Single line, Four corners, X, Blackout / Coverall | Línea, Cuatro esquinas, X, Tabla llena | Blackout = "Tabla llena": **Owner**. The other names: client to confirm. |
| Home, History, Settings, Play | Inicio, Historial, Configuración, Jugar | Client to confirm. |

## Acceptance criteria
### Which language
- **AC-1:** Given the device language is Spanish in any region (es, es-ES, es-MX, es-US, es-419, and so on), when the user opens the app, then all text the app supplies is in Spanish.
- **AC-2:** Given the device language is anything other than Spanish (English, French, Portuguese, Chinese, and so on), when the user opens the app, then all text the app supplies is in English.
- **AC-3:** Given the device lists several preferred languages, then the app uses Spanish only when Spanish ranks above English in that list, following the platform's normal language choice. Given neither is listed, the app uses English. **Known gap on Android:** Compose resources read only the device's first language, so with an unsupported first language and Spanish second (e.g. pt-BR, es-MX) the app's text is English, and the launcher name may not match it ([tech debt #15](../../exec-plans/tech-debt-tracker.md)).
- **AC-4:** Given the user changes the device language while Bingle is in the background, when they return to Bingle, then it shows the new language, with no restart prompt, and nothing the user was doing is lost: the open screen, a Game in Play with its Calls, and a Card or Pattern being edited. If the operating system restarts the app on a language change, it reopens where the user was, as after any background restart.

### What is translated
- **AC-5:** Given Spanish, then every text the app supplies is in Spanish on both platforms: screen titles and top bars, buttons, menus, tabs, dialogs and alerts, empty states, error and validation messages, snackbars, banners and toasts, confirmations, placeholders and hints, and every accessibility label, hint and action (TalkBack content descriptions, VoiceOver labels and custom actions).
- **AC-6:** Given Spanish, then the built-in Pattern names are shown in Spanish (see the table) everywhere they appear: the Pattern library, the Pattern picker, the Pattern chips in Play, the Bingo! dialog, Game detail, History and the Finished game view, including Games finished before the language changed.
- **AC-7:** Given Spanish, then the domain words in the UI use the Spanish terms in the table above, the same word for the same term on every screen and on both platforms.
- **AC-8:** Given Spanish, then the Spanish is neutral Latin American: "ustedes" and never "vosotros", no words used only in Spain, and the informal "tú" form of address throughout, never "usted".

### What is not translated
- **AC-9:** Given any language, then text the user typed is shown exactly as typed: Game nicknames, custom Pattern names and Card numbers.
- **AC-10:** Given Spanish, then the B-I-N-G-O column letters, the letters on the Play board, and Calls such as "B 12" keep the US 75-ball form, and only the words around them are translated (for example, the message after removing a Call says, in Spanish, that "B-7" was removed).
- **AC-11:** Given Spanish, then the app's name on the home screen, in the app switcher and in system settings is "Binguerito". Given any other language, it is "Bingle". Inside the app, wherever the app names itself, the same rule applies.

### Dates, times, counts
- **AC-12:** Given Spanish, then every date and time is formatted for the device language and region, with Spanish month and day names (for example, "15 de diciembre de 2026"), in the Game list, Game detail, Create and Edit game, History and the Finished game view. Given English, dates look as they do today.
- **AC-13:** Given Spanish, then every count reads correctly for 0, 1 and more, with the right singular or plural noun and agreement: "1 cartón", "3 cartones", "1 partida activa", "2 partidas terminadas", "0 números cantados". This covers every count the app shows today, for example the marked-Cards count in Play, the Call count, the incomplete-Cards notice, and the counts in the delete prompts (spec 009 AC-5, AC-13).
- **AC-14:** Given Spanish, then numbers inside sentences use the device's digits and grouping. Card numbers and Calls (1 to 75) need no grouping.

### Layout
- **AC-15:** Given Spanish, on the smallest supported phone (an iPhone SE-sized screen, or the iPhone 16e simulator, and a 360dp-wide Android phone on the lowest supported API; owner, 2026-12-15: the agent checks Android on API 34 and the owner checks API 26 by hand), in portrait and in landscape (Play side by side, spec 010 AC-19), then no text on any screen, dialog or menu is clipped, cut off mid-word, or overlapping other content. Text that doesn't fit on one line wraps or the area scrolls; a short label may end with an ellipsis only where the full text is also available (for example, a long top-bar title).
- **AC-16:** Given Spanish with the largest standard font size on Android and the largest standard Dynamic Type size on iOS then AC-15 holds, and every button and touch target keeps its full label readable and stays at least 48dp / 44pt.
- **AC-16a:** Given Spanish with the extra-large accessibility sizes (iOS AX sizes, Android's largest font scale), then AC-15 holds on every screen except Play, where text may wrap and the Play area may scroll more, as long as nothing is clipped or overlapping. **Exception (owner, 2026-12-15):** the top bars, where text buttons leave no room for the title, and the FREE cell in the Card editor are already broken at these sizes in English too. They are deferred to [tech debt #14](../../exec-plans/tech-debt-tracker.md). **Exception (owner, 2026-12-15):** on iOS, the Play strip (latest call, counts, All calls) stops growing at the largest standard size (XXXL), so the board keeps its space; its text stays readable in full.
- **AC-17:** Given Spanish, then the Play screen keeps the layout of spec 010: the Pattern chips stay on one line (scrolling sideways if needed), the strip with the latest Call and the count fits, and the board and the Cards row lose no space to longer text.

### Completeness and review
- **AC-18:** Given a build intended for release, then every English text the app supplies has a Spanish version on both Android and iOS. A missing or empty Spanish text fails an automated check before release; it is never found by a user as a mix of English and Spanish on one screen.
- **AC-19:** Given a Spanish text with a value in it (a nickname, a count, a Call), then it shows the same values as its English version, so no value is dropped or swapped.
- **AC-20:** Given the Spanish texts are written, then the client reviews all of them in a spreadsheet (every English text next to its Spanish, with a note on where it appears) and approves them, or their corrections are applied, before the first release that includes Spanish. The owner and the client then check the Spanish on screen in a build of the app, during implementation.

### Offline
- **AC-21:** Given the device has no network connection and the user is not signed in, then everything in this spec works as it does online.

## Edge cases & errors
- **A custom Pattern named like a translated built-in:** e.g. a custom "Línea" created in English, then the device switches to Spanish, where the built-in Single line is also "Línea". A new custom name that matches a built-in name in either language is refused, with the same message as for a built-in name today (spec 005). An existing custom Pattern that now matches is not renamed and is shown exactly as typed.
- **Spanish without a region, or an unusual region (es-GQ, es-PH):** still Spanish (AC-1).
- **Spanish as a secondary language** with French first: whatever the platform's normal language choice picks (AC-3).
- **Language changed during a dialog or while typing in the Card editor:** what the user typed and the open dialog survive (AC-4); the dialog's text shows in the new language.
- **Error messages from the system** (for example, a storage error the app shows as-is): the app's own wording around it is translated; the text from the operating system is in the operating system's language.
- **Screen readers in Spanish:** Calls are read as the letter plus the number (e.g. "B 7"), with the state in Spanish ("cantado", "no cantado"), so TalkBack and VoiceOver pronounce them in the Spanish voice.
- **Gender and agreement:** "partida" is feminine, "cartón" masculine; adjectives and past participles agree ("partida eliminada", "cartón eliminado").
- **Existing data:** nothing stored changes; switching back to English shows everything in English again.

## UX notes
- No new screens. Every existing screen, dialog and state of specs 001 to 010 gets a Spanish version.
- The longest Spanish texts to check by hand are likely the delete warnings (spec 009), the empty-cells-as-FREE notice (spec 008), the incomplete-Cards notice in Play, and the Pattern chips.
- Screens to check on screen in Spanish during implementation (AC-20): Home with Games, Create game, Game detail, the Card editor with a validation error, Play (portrait and landscape) with the Bingo! dialog, History, the Finished game view, Settings, the Pattern library and editor, and each delete prompt.

## Open questions
- [x] **Q1. App name.** Decided (owner, 2026-12-15): "Binguerito" in Spanish, "Bingle" in every other language (AC-11).
- [x] **Q2. Bingo vocabulary.** Decided (owner, 2026-12-15): Pattern = "modo de juego" ("Modos de juego"), FREE = "LIBRE", Blackout = "Tabla llena". The other words in the table are proposals, which the client confirms in the review spreadsheet (AC-20).
- [x] **Q3. Form of address.** Decided (owner, 2026-12-15): informal "tú" (AC-8).
- [x] **Q4. Store listing.** Decided (owner, 2026-12-15): out of scope for 011. A Spanish Play Store and App Store listing is a separate task.
- [x] **Q5. Several preferred languages.** Decided (owner, 2026-12-15): follow the platform's normal choice (AC-3).
- [x] **Q6. Smallest supported phone.** Decided (owner, 2026-12-15): an iPhone SE-sized screen (or the iPhone 16e simulator) and a 360dp-wide Android phone on the lowest supported API (AC-15).
- [x] **Q7. Accessibility font sizes.** Decided (owner, 2026-12-15): yes on every screen; Play may wrap and scroll more (AC-16a).
- [x] **Q8. Custom Pattern name clashes.** Decided (owner, 2026-12-15): a new custom name that matches a built-in name in either language is refused; existing custom Patterns are not renamed (Edge cases).
- [x] **Q9. Review.** Decided (owner, 2026-12-15): the client reviews a spreadsheet of the texts; the owner and the client then check the Spanish in a build during implementation (AC-20).
