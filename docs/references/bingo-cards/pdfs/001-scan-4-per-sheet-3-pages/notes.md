# 001: phone-scanned PDF, 4 cards per sheet, 3 pages

- **Source:** a 3-page PDF made with phone scanner apps (CamScanner, OKEN Scanner), not exported from a computer. Each page is one sheet of 4 cards (2×2): 12 cards in all.
- **Page 1:** full color, light watermark. **Page 2:** color, dense diagonal name watermarks over the digits. **Page 3:** black-and-white scan with name watermarks.
- **Text layer:** page 3 has embedded text, but it holds only the watermark words, not the card numbers. Pages 1 and 2 have none. Reading the embedded text first must not trust page 3: OCR is needed on every page.
- **Not card numbers:** the header (prizes, date, time, phone number), `TABLA # nnnnnnn` serials, the vertical `(C-N-B-Z-E-R-O-P-L-K) $600 C/U` strip between the cards, `CODIGO` and the footer text.
- **FREE center:** printed `FECHA` and a date (`03/12/2026`): 03 and 12 are valid B numbers, so the center must never be read as a number.
- **Header:** the B-I-N-G-O letters are artwork, not text.
- Names, numbers and the phone number are mock data (confirmed by the owner, 2026-12-20).
