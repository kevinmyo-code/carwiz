# Maker code titles

Otto names a manufacturer code, such as P1259 on a Honda, from two places. `shared/obd/dtc/maker-codes.csv` is the public dtc-database list, which nobody has checked in full against the makers' own documents. The [2026-12-21 fact-check](fact-check-2026-12-21.md) compared parts of it, and dropped the rows that one make's file had copied from another maker's. `shared/obd/dtc/checked/` holds the titles that were checked. A checked title wins.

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
| `honda.csv` | Honda Service Bulletin 03-020, 2010 edition, and the 2000 Civic Si manual | The codes that Honda added after 2003, and P1399. Read on charm.li, a public third-party copy of Honda's manuals. The 2010 titles were read by eye from page scans. |
| `mazda.csv` | [Mazda's 1999 to 2001 Miata manual](https://www.mellens.net/mazda/Mazda-Miata-1999-2001.pdf) and [code list](https://www.mellens.net/mazda/mazda_miata_extra_manual/mazda_trouble_codes.pdf) | Mazda's own code tables. |
| `mazda.csv` | [An owner's dump of the 1999 Miata's engine computer](https://ecuhacking101.blogspot.com/2011/01/nb-miata-obd-mode-3-and-dtcs.html) | Nine codes that the manual leaves out. |
| `mazda.csv` | Mazda bulletins, NHTSA 10160555 and 10110992 | What P1738 and P1794 mean on Skyactiv cars. |
| `suzuki.csv` | [The Swift Sport manual](https://www.manualslib.com/manual/1067391/Suzuki-Swift-Sport-2004.html) and the SX4, Jimny, and Ignis manuals on ManualsLib | Suzuki's own code tables. P1610 to P1614 come from the Ignis manual and may be for its diesel engine. |
| `ford.csv` | [Ford's code list of October 2007](https://cdn.shopify.com/s/files/1/0067/5813/7919/files/Ford_Master_DTC_List.pdf) | Ford's own list of every code. Read as a copy on a parts shop's site. The file holds only the 20 codes where the public list gave another maker's title or the opposite sense, such as high for low. |
| `gm.csv` | GM's 2000 Express van manual on manuals.autorepairshq.com, GM bulletin PIP5729 (NHTSA 10176315), and NHTSA's summary of GM's message about the 2002 Sunfire | P1114, P1115, and P1404 come from the manual, P1682 from the bulletin, and P1683 from the message. The site is a public third-party copy of GM's manuals. |
| `toyota.csv` | Toyota's 2001 Avalon and Lexus ES 300 manuals on manuals.autorepairshq.com, and Toyota bulletin T-SB-0058-13 (NHTSA 10134184) | P1150, P1153, and P1155 are about bank 2, not bank 1. P1605 means rough idling on newer cars. |
| `mitsubishi.csv` | The 2008 and 2010 Evo X service manuals, the 2012 Outlander manual, a Road Race Engineering code list, and one bulletin | Linked in [the Mitsubishi page](mitsubishi-coverage.md#maker-codes-and-full-playbooks). Most titles come from the Evo X and are inferred for the other cars. |
| `chrysler.csv` | The factory manuals of the 2000 and 2001 Cherokee, read on charm.li | Linked in [the Jeep XJ page](jeep-xj-coverage.md). |
| `chrysler.csv` | Chrysler bulletins, NHTSA 10169244, 10139637, and 10138979 | P1404 on the 3.6 V6, and P1451 and P1477 on the 6.7 diesel. The older meaning of P1477 comes from the public list. |
| `nissan.csv` | The factory manuals of the 1996 to 1998 240SX, read on charm.li | Linked in [the Nissan S13 page](nissan-s13-coverage.md#maker-codes). |
