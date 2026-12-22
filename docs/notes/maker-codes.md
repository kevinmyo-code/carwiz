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
| `bmw.csv` | [BMW's own chart in the 2003 325i manual](https://charm.li/BMW/2003/325i%20Sedan%20%28E46%29%20L6-2.5L%20%28M54%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/BMW%20Specific%20Diagnostic%20Trouble%20Codes/P1513%20-%20P1531/), and the code pages of the 2007 M5, 2009 328i, and 2009 550i, read on charm.li | 17 titles that the public list lacks or gets wrong. The chart says that P1421 is bank 2 and P1423 is bank 1. [Five titles](#codes-with-two-meanings) name a second meaning. |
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
| `chrysler.csv` | The factory manuals of the 2000 and 2001 Cherokee, read on charm.li | Linked in [the Jeep XJ page](jeep-xj-coverage.md). [Seven titles](#codes-with-two-meanings) name a second meaning from another Chrysler, Dodge, or Jeep. |
| `chrysler.csv` | Chrysler bulletins, NHTSA 10169244, 10139637, and 10138979 | P1404 on the 3.6 V6, and P1451 and P1477 on the 6.7 diesel. The older meaning of P1477 comes from the public list. |
| `nissan.csv` | The factory manuals of the 1996 to 1998 240SX, read on charm.li | Linked in [the Nissan S13 page](nissan-s13-coverage.md#maker-codes). |

## Codes with two meanings

Some makers used one code for two faults. Each of these titles names both. Where a playbook covers the code, it tells the owner which cars have which. The [2026-12-21 fact-check](fact-check-2026-12-21.md#entries-that-landed-the-same-day) read the code index of 467 Chrysler, Dodge, and Jeep models from 1996 to 2013 to find Chrysler's.

| Code | Second meaning, or both | Page |
| --- | --- | --- |
| Chrysler P1295 | Accelerator position sensor supply too low | The 2001 Cherokee table in its own row |
| Chrysler P1698 | No message from the engine computer | The 2001 Cherokee table in its own row |
| Chrysler P1718 | A computer could not save to its own memory, 2011 and newer | [2012 Avenger](https://charm.li/Dodge%20and%20Ram/2012/Avenger%20V6-3.6L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1718/) |
| Chrysler P1744 | The CVT of a Compass or Patriot is overheating | [2011 Compass](https://charm.li/Jeep/2011/Compass%202WD%20L4-2.4L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1744/) |
| Chrysler P1745 | Line pressure too high for too long, 2006 and newer | [2012 Avenger](https://charm.li/Dodge%20and%20Ram/2012/Avenger%20V6-3.6L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1745/) |
| Chrysler P1749 | Throttle valve position sensor low, Ram diesel | [2009 Ram 2500](https://charm.li/Dodge%20and%20Ram/2009/RAM%202500%20Truck%202WD%20L6-5.9L%20DSL%20Turbo/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1749/) |
| Chrysler P1765 | Switched battery voltage, front-wheel-drive cars | [2000 300M](https://charm.li/Chrysler/2000/300M%20V6-3.5L%20VIN%20G/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1765/) |
| BMW P1519, P1520, P1522 | The oil condition sensor on later V8s, and a VANOS unit on the M52, S52, and M62 | [2009 550i](https://charm.li/BMW/2009/550i%20Sedan%20%28E60%29%20V8-4.8L%20%28N62TU%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1519/), [1999 328i list](https://charm.li/BMW/1999/328i%20%28E46%29%20L6-2793cc%202.8L%20DOHC%20%28M52%20TU%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/P1476/) |
| BMW P1523 | An electrical fault of the intake VANOS solenoid on the M54, and a jammed exhaust VANOS on the M52 | [2003 chart](https://charm.li/BMW/2003/325i%20Sedan%20%28E46%29%20L6-2.5L%20%28M54%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/BMW%20Specific%20Diagnostic%20Trouble%20Codes/P1513%20-%20P1531/), [1999 328i list](https://charm.li/BMW/1999/328i%20%28E46%29%20L6-2793cc%202.8L%20DOHC%20%28M52%20TU%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/P1476/) |
| BMW P1624 | The pedal sensor supply on the M54, and a thermostat that is too cold on the M52 | [1998 328i list](https://charm.li/BMW/1998/328i%20%28E36%29%20L6-2793cc%202.8L%20DOHC%20%28M52%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/P1624/) |

- **P1697.** The title no longer says that the engine computer failed. [The 2008 chart](https://charm.li/Chrysler/2008/300%20SRT-8%20V8-6.1L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1697/) programs the mileage first, and replaces the computer only if that fails.
- **P1756.** The title has no pressure figure, because [Ram diesels](https://charm.li/Dodge%20and%20Ram/2009/RAM%202500%20Truck%202WD%20L6-5.9L%20DSL%20Turbo/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1756/) use 35 to 40 PSI where the Cherokee uses 15 to 20.
- **P1683.** The title stays, although [the 2006 to 2008 Crossfire manual](https://charm.li/Chrysler/2006/Crossfire%20SRT-6%20V6-3.2L%20SC%20VIN%20N/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1683/) says to ignore the code on that car.
- **P1390 and P1499.** Chrysler uses P1390 for a timing belt that skipped a tooth, and P1499 for the hydraulic fan of the Grand Cherokee. Neither has a playbook yet.
