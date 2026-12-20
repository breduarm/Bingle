# 002: phone-scanned PDF, regular and lucky numbers cards, 8 pages

- **Source:** an 8-page PDF made with a phone scanner app (OKEN Scanner). Each page is one sheet of 4 cards (2×2): 32 cards in all.
- **Pages 1–5:** 20 regular cards (serials `0125765`–`0125780`, then `0125785`–`0125788`: `0125781`–`0125784` are not in the file).
- **Pages 6–8:** 12 lucky numbers cards (serials `0064901`–`0064912`) with a different header. Blank cells are blank paper; the center prints `FECHA` and a date and is FREE. Each card's shape is a built-in lucky Pattern (spec 014 AC-29a): "1", "=", "4", "7" on each page, in that order. `kind` and `luckyPattern` in `expected.json` are what import infers with only the built-in lucky Patterns in the library.
- **Watermarks:** heavy diagonal names in blue and black over every page, crossing many digits.
- **Not card numbers:** header prizes, date, time and phone number; a mini 5×5 number grid printed inside the lucky pages' header art; serials; the vertical `(C-N-Z) $200 (S-R-U) $250 (A-K-L-W) $300` strip; `CODIGO`; footer text; the `41` ball in the lucky cards' background art.
- Names, numbers and the phone number are mock data (confirmed by the owner, 2026-12-20).
