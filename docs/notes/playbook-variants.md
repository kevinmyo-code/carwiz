# Make and model playbook variants

A playbook variant tells Otto what a carmaker's own bulletin says about one code on one car. When the user asks about a code, `code_playbook` adds every variant that fits the car on the call, before the general causes, with its source. The table is `BULLETIN_VARIANTS` in `shared/garage/.../playbook/BulletinVariants.kt`. Written 2026-12-17.

Variants come from two kinds of source. A maker's bulletin is a fact about the car. An owner report is what owners and mechanics commonly find, and Otto says so, never states it as fact, and has the user run the test before buying parts. Bulletins are in `BulletinVariants.kt`, owner reports in `OwnerReportedVariants.kt`, and Otto gives bulletins first.

## Rules for a bulletin variant

- Write a variant only from a manufacturer communication that NHTSA publishes, and cite its NHTSA id. Add the maker's bulletin number when the bulletin itself was read.
- Read the bulletin PDF when it exists. The CSV summary alone is enough only when it states the cause or the fix, and the variant then says no more than the summary.
- Write the finding in our own words. Do not paste the summary. [Whether Otto may quote bulletin text is an open question](../recommendations/vehicle-knowledge-sources.md#nhtsa-recalls-complaints-communications-and-investigations).
- Match on make, model, and model years. Add the engine size or the fuel type when the bulletin names them. A detail that the match names must be known on the car, or the variant stays silent. A build date limit goes in the words, because the app does not know the build date.
- Skip a bulletin that names a code but gives no cause and no fix, such as a "dealer message" asking for parts to inspect.

## Rules for an owner report

Kevin asked on 2026-12-17 for common issues from what Claude knows plus forums, each with a test and a fix.

- Name a cause only if owners or mechanics report it as a pattern for that car or engine, not a single story and not advice that fits any car.
- Link at least one public page that was opened and read and that names the cause for that car, and that agrees with what Claude knows. Kevin chose this bar on 2026-12-17, over two independent pages. Content farms that write "P0171 causes" pages for every car do not count.
- Write the issue, the test, and the fix in our own words. Never paste forum text. [The sources note](../recommendations/vehicle-knowledge-sources.md#reddit-and-forums) says forum posts belong to their writers.
- Give a test the user can do in the driveway or with Otto's live data, and the usual fix.

## How to find candidates

`python tools/playbooks/find_bulletins.py --make FORD --model F-150 --codes P0420,P0430` lists every communication that names the codes. The bulletin PDF is usually at `https://static.nhtsa.gov/odi/tsbs/<year>/MC-<NHTSA id>-0001.pdf`. The year is often, but not always, the year NHTSA received it. Older communications have no PDF there.

## What the tester cars got

| Car | Variants | Notes |
| --- | --- | --- |
| Ford F-150, 3.5 EcoBoost | P0420 and P0430, 2021 only | No bulletin names P0171 to P0175 for the 3.5 EcoBoost. The 2022-2023 PowerBoost hybrid has emission recall 24E04. The 2.7, 3.3, and 5.0 engines have more. |
| Mitsubishi Outlander | P0171 for 2014-2016, P0420 for 2008-2010 2.4L | Both are false codes fixed by software. |
| Mitsubishi Lancer Evolution X | None | The 2009-2010 P0420 bulletin covers the 2.4L Lancer, not the Evolution. |
| Honda K-series | P0171 on the 2003 Accord and 2007-2008 CR-V, P0420 on the 2003 Accord and Element | No bulletin for the Civic Si, RSX, or TSX names these codes. The FD2 Civic Type R was not sold in the US. |
| Mazda MX-5 | P0171 for 2016-2023, P0172 for 2016-2018 | The NB and NC have EVAP bulletins only. |
| Jeep Cherokee XJ | P0420 for 1996 | |
| BMW E46, B48, B58 | None | No BMW communication in the files names a P0 code in its summary. BMW bulletins use BMW's own fault codes. |
| Suzuki Swift Sport | None | Not sold in the US, so NHTSA has nothing. |

## Owner reports so far

A search on 2026-12-17 checked the tester cars for P0171 to P0175, P0420, and P0430. Four patterns met the rules above.

| Car | Codes | Pattern |
| --- | --- | --- |
| BMW E46 3 Series sixes, 1999-2006 | P0171, P0174 | Vacuum leaks: intake boot, CCV hoses, DISA O-ring, oil cap seal |
| Jeep Cherokee XJ 4.0, 1996-2001 | P0171, P0174 | Injector O-rings, CCV hose, throttle body bellows |
| Ford F-150 and Explorer 3.5 EcoBoost, 2011-2020 | P0171, P0174 | Fuel rail pressure sensor reads wrong |
| Ford F-150 3.5 EcoBoost, 2011-2020 | P0420, P0430 | Aftermarket converters fail the monitor; Ford converters clear it |

No pattern was found for the Outlander, the K-series Hondas, the Evo X, the Swift Sport, the MX-5, or the B48 and B58 on these codes. Forum knowledge for those cars is mostly about misfires, boost leaks, and EVAP, which come with those playbooks.

## Candidates for the codes that come next

These name a code that has no playbook yet. Read each bulletin before writing its variant.

| NHTSA id | Car | Codes | What it says |
| --- | --- | --- | --- |
| 10058096 | 2011-2013 F-150 EcoBoost | P0300 to P0306 | Misfires on the turbocharged direct injection engines |
| 10165706 | 2019 F-150 Limited, 3.5 high output | P0300 to P0306 | A wrongly built muffler causes misfire or low power |
| 10144908 | 2016-2017 F-150 2.7 | P0300 to P0306, P0316 | Oil consumption with smoke and misfire |
| 10024797 | 2007-2008 Outlander | P0300 to P0306 | Engine computer reprogram for misfire codes and rough idle |
| 10172186 | 2011-2013 Outlander Sport, Outlander, Lancer | P0300 | False misfire code fixed by software |
| 10177705, 10198582 | 2015-2020 F-150 2.7 | P0128 and others | Coolant temperature sensor or its wiring |
| 630973 | 2002 RSX | P0128 | Cooling system code |
| 10129576 | 2006-2015 MX-5 | P0441, P0442, P0455, P0456 | How to find the EVAP leak, starting at the filler cap |
| 10032546 | 2006-2007 MX-5 | P0455 | Poor seal between the filler pipe and the cap |
| 609988 | 1997-2000 Cherokee | P0442, P0455, P0456 | Misdiagnosed leak detection pump |
| 10118837 | 2011-2013 TSX, 2013 ILX | P0455, P0456 | Fuel cap gasket too stiff to seal |
