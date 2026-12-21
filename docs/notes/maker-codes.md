# Maker code titles

Otto names a manufacturer code, such as P1259 on a Honda, from two places. `shared/obd/dtc/maker-codes.csv` is the public dtc-database list, which nobody has checked against a maker's own documents. `shared/obd/dtc/checked/` holds the titles that were checked. A checked title wins.

## Rules for a checked title

- Put the row in the file of its make family, such as `honda.csv` for Honda and Acura. The first column is the family's name in `MakerFamily`.
- Write each row as family, code, source page, title. Quote a title that holds a comma.
- Take the title from one public page that was opened and read, that is about that make, and that agrees with what Claude knows. Prefer the maker's own bulletin or service manual.
- Add only codes in the maker ranges, such as P1. A generic code already has a title, so its row is never read, and a test fails on it.
- When a maker uses one code for two faults on different models, name both in the title.

## Sources

| File | Source | What it is |
| --- | --- | --- |
| `bmw.csv` | The owner thread or the VANOS specialist's page in each row | Four titles that the public list lacks or gets wrong. Pages disagree on which bank P1421 and P1423 name, so the P1423 title says "One Bank". |
| `honda.csv` | [Honda Service Bulletin 03-020](https://www.s2000.club/recalls/Service%20Bulletin%2003-020%20OBD%20II%20DTCs%20and%20Their%20Associated%20Monitors.pdf), March 2003 | Honda's own list of every code on its OBD II models up to 2003, except the Passport. Read as a copy on an owners' club site. |
