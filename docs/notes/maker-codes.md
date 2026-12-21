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
| `honda.csv` | [Honda Service Bulletin 03-020](https://www.s2000.club/recalls/Service%20Bulletin%2003-020%20OBD%20II%20DTCs%20and%20Their%20Associated%20Monitors.pdf), March 2003 | Honda's own list of every code on its OBD II models up to 2003, except the Passport. Read as a copy on an owners' club site. |
| `mitsubishi.csv` | The 2008 and 2010 Evo X service manuals, a Road Race Engineering code list, and two bulletins | Linked in [the Mitsubishi page](mitsubishi-coverage.md#maker-codes-and-full-playbooks). Most titles come from the Evo X and are inferred for the other cars. |
| `chrysler.csv` | The factory manuals of the 2000 and 2001 Cherokee, read on charm.li | Linked in [the Jeep XJ page](jeep-xj-coverage.md). |
| `nissan.csv` | The factory manuals of the 1996 to 1998 240SX, read on charm.li | Linked in [the Nissan S13 page](nissan-s13-coverage.md#maker-codes). |
