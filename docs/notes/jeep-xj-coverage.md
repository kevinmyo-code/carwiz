# Jeep Cherokee XJ coverage

This page records what Otto knows about the Jeep Cherokee XJ, sold in the US from 1984 to 2001. It lists each source, what the source confirmed, what was left out, and the gaps. Written 2026-12-21. No XJ has been connected to Otto yet.

An ELM327 adapter reads the 1996 to 2001 cars. It cannot read an older one, so an older XJ gets guides only. The bulletins and owner reports are in `JeepVariants.kt`, the maker codes in `ChryslerPlaybooks.kt`, the guides in `JeepXjRepairGuides.kt`, and the code titles in `shared/obd/dtc/checked/chrysler.csv`. See [playbook variants](playbook-variants.md), [repair guides](repair-guides.md) and [maker codes](maker-codes.md) for the rules.

## What each car got

| Car | Bulletins | Owner and mechanic reports | Guides |
| --- | --- | --- | --- |
| 1987-1995 4.0 | None, no OBD-II | None | Crank sensor, thermostat, neutral safety switch, oil filter adapter. From 1991 also cap and plugs, throttle body, oil leaks, fans, coolant |
| 1996-1999 4.0 | Misfire, P1763, P0107, open fuses (1999), vapor leaks, P1398 | Crank sensor, cam pickup, exhaust manifold, neutral safety switch, P1494 hose (from 1997) | The same, with the oil filter adapter only to 1996 |
| 2000-2001 4.0 | Two for a hot restart misfire, exhaust valves, vapor leaks | Cracked 0331 head, crank sensor, neutral safety switch, P1494 hose | Coil rail in place of cap and plugs. The 2001 adds reading codes with the key |
| 2.5 four-cylinder | The ones that name no engine: P1763, P0107, open fuses, vapor leaks, P1398 | Neutral safety switch | Neutral safety switch, and reading codes with the key on a 2001 |

`BulletinVariants.kt` and `OwnerReportedVariants.kt` already held P0420 for 1996, P0443 for 1999, and the vacuum leak report for P0171 and P0174. The 4.0 already had a leak map.

## Bulletins

NHTSA holds no PDF for any of these, so `read_bulletin.py` prints only a summary. The full text was read on the factory manual copies at charm.li, and each number below links to it.

| Number | NHTSA id | Codes | Cars | What the text says |
| --- | --- | --- | --- | --- |
| [09-003-03](https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Multiple%20Cylinder%20Misfire/Overview/) | 10003538 | P0300 to P0306 | 1999-2001 4.0 | Exhaust valves close slowly from carbon and no rotation. |
| [18-031-03](https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Fuel%20System%20-%20Hot%20Start%20Misfire%2FMIL%20ON%2FDTC%27s%2FRough%20Idle/) | 10003986 | P0303 | 2000-2001 4.0 | Fuel boils in injector 3 after a hot stop. Fit an insulating sleeve. |
| [18-039-03](https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20Rough%20Idle%20Following%20A%20Hot%20Soak/Overview/) | 10005644 | P0303 | 2000-2001 4.0 automatic | Software runs the fans sooner. It names no code. P0303 is inferred, because it follows 18-031-03 for the same fault. |
| [18-22-98](https://charm.li/Jeep/1998/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/MIL%20ON%2C%20Engine%20Misfire%20DTC%27s%20Set/Overview/) | 601582 | P0300 to P0306 | 1996-1998 4.0 | Revised valve springs and a carbon clean. It replaced 18-31-97, NHTSA 54178. |
| [21-04-00](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/TCM%20-%20MIL%20ON%2FDTC%20P1763%20Set/) | None found | P1763 | 1996-1999, RE automatic | False code from a newly machined valve body. Software fixes it. It replaced 18-07-99, NHTSA 604971. |
| [18-08-00](https://charm.li/Jeep/1998/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/MIL%20ON%2C%20Erroneous%20DTC%20P0107%20Set/Overview/) | None found | P0107 | 1996-1998 | False code on a downhill coast at altitude. It replaced 18-03-99, NHTSA 604104. |
| [18-09-99](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/DTC%27s%20-%20Caused%20By%20Open%20Fuses/) | 606055 | P0132, P0135, P0138, P0141, P0443, P0743, P1495 | 1999 | Parts replaced for nothing when a fuse is blown or missing. |
| [25-004-01](https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Evaporative%20System%20-%20Leak%20and%20DTC%20Diagnostics/) | 620071 | P0442, P0455, P0456 | 1998-2001 | A purge valve stuck open is an internal leak. |
| [25-003-01](https://charm.li/Jeep/1997/Cherokee%202WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/PCM%20-%20MIL%20ON%2FErroneous%20DTC%20P1398%20%28or%20%24BA%29/) | None found | P1398 | 1996-1997 | False code from a voltage dip at the engine computer. |

Several of these also cover the Wrangler and Grand Cherokee of the same years. This work was for the XJ only, so those cars do not get them yet.

## Owner and mechanic reports

| Codes | Cars | Source | What it confirmed |
| --- | --- | --- | --- |
| P0320, P0335, P1391 | 1996-2001 4.0 | [1A Auto](https://www.1aauto.com/top-common-engine-problems-1984-2001-jeep-cherokee-suv/video/53347), [Cherokee Forum how-to](https://www.cherokeeforum.com/how-tos/a/jeep-cherokee-1984-2001-how-to-replace-crankshaft-position-sensor-398969) | The crank sensor fails, with stalling or a crank and no start. The rpm test is general knowledge. |
| P0340, P1391 | 1996-1999 4.0 | [One thread](https://www.cherokeeforum.com/f2/cam-sensor-hard-failure-213190), [another](https://www.cherokeeforum.com/f2/p0340-cam-shaft-sensor-175258/?nojs=1) | Both are 1999 cars that a new pickup in the distributor fixed. The earlier years are inferred. |
| P0300, P0303, P0304 | 2000-2001 4.0 | [Head overview](https://www.cherokeeforum.com/f2/00-01-xj-cracked-cylinder-head-overview-118922/) | The 0331 head cracks between cylinders 3 and 4. The page describes the signs. The cylinder codes are inferred from the place of the crack. |
| P0133, P1195 | 1996-1999 4.0 | [1A Auto](https://www.1aauto.com/top-common-engine-problems-1984-2001-jeep-cherokee-suv/video/53347), [1999 manual, P1195](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/Code%20Descriptions%20%26%20Possible%20Causes/P1195%201%2F1%20O2%20Sensor%20Slow%20During%20Catalyst%20Monitor/) | The manifold cracks at its welds, and the manual lists an exhaust leak as a cause of these codes. No page puts the two together, so that link is inferred. |
| P0705, P1899 | 1996-2001 | [Switch write-up](https://www.cherokeeforum.com/f51/cf-neutral-safety-switch-n-s-s-refresh-how-182998/), [another](https://jeepin.com/?p=107) | Dirt in the neutral safety switch, and how to clean it. The codes come from the factory charts. |
| P1494 | 1997-2001 4.0 | [Owner thread](https://www.cherokeeforum.com/f2/2001-4-0l-cherokee-check-engine-light-p1494-11461/), [1999 manual, P1494](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/Code%20Descriptions%20%26%20Possible%20Causes/P1494%20Leak%20Detection%20Pump%20Switch%20or%20Mechanical%20Fault/) | One owner's 2001 was fixed by a new vacuum elbow, and the manual lists the hose as a cause. Otto says it is one owner. |

## Maker codes

The checked titles come from [the 2001 Cherokee code table](https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/Diagnostic%20Trouble%20Code%20Descriptions/) and, for the Aisin AW4 automatic, the 2000 Cherokee's chart for each code. P1718 and P1742 to P1749 were missing from the public list. Their titles name the AW4, because other Chrysler automatics use some of the same numbers for other faults. [The maker code notes](maker-codes.md#codes-with-two-meanings) list those faults, and the playbooks for P1744, P1745, P1749, and P1718 tell them apart.

- P1698 has two meanings on the 2001, no message from the transmission computer and none from the engine computer. The 1996 manual gives it as a failed memory write in the engine computer. The title names all three.
- P1281, P1282 and P1450 keep the public list's titles.
- The causes in `ChryslerPlaybooks.kt` follow the 1999 Cherokee's possible cause lists. The costs are estimates, as in the other playbooks. No page was read for them.
- The governor pressure codes, P1756 to P1765, have checked titles but no playbook, because their cause lists were not read.

## Guides

| Guide | Cars | Source | What it confirmed |
| --- | --- | --- | --- |
| `xj-read-codes-with-key` | 2001, any engine | [page](https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Reading%20and%20Clearing%20Diagnostic%20Trouble%20Codes/Reading%20Diagnostic%20Trouble%20Codes/Without%20Scan%20Tool/) | The key sequence, the codes on the odometer, and what P1684 and done mean. |
| `xj-coil-rail` | 2000-2001 4.0 | [page](https://charm.li/Jeep/2000/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Ignition%20Coil/Service%20and%20Repair/) | How the rail comes off and goes back, and 250 inch pounds. The 2000 manual's description and plug pages give the cylinder pairs, the 0.035 inch gap and 30 foot pounds. |
| `xj-cap-rotor-plugs-wires` | 1991-1999 4.0 | [page](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Tune-up%20and%20Engine%20Performance%20Checks/Spark%20Plug/Service%20and%20Repair/) | The boots, the gap and 26 to 30 foot pounds. The 1999 manual's cap page gives the cap checks. The years before 1999 are inferred. |
| `xj-neutral-safety-switch` | 1987-2001, any engine | [page](https://www.cherokeeforum.com/f51/cf-neutral-safety-switch-n-s-s-refresh-how-182998/) | Every step. [A second write-up](https://jeepin.com/?p=107) agrees and names a 12 millimeter bolt where the first names 13. |
| `xj-throttle-body-idle-valve` | 1991-2001 4.0 | [page](https://www.cherokeeforum.com/f51/tbi-iac-cleaning-179079/) | The steps and both torques, from a 1997 4.0. The page names no symptoms, so the signs are inferred. The warning not to push or twist the valve's tip is general knowledge. |
| `xj-oil-filter-adapter` | 1987-1996 4.0 | [page](https://www.cherokeeforum.com/how-tos/a/jeep-cherokee-1984-1996-how-to-repair-oil-filter-adapter-leak-399063) | The steps and the three O-rings. Its 30 to 40 foot pounds disagrees with [the factory tables](#facts-from-other-pages), so the guide gives theirs. |
| `xj-find-oil-leak` | 1991-2001 4.0 | [page](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Testing%20and%20Inspection/Component%20Tests%20and%20General%20Diagnostics/Diagnosis%20and%20Testing%20Procedures/Checking%20For%20Oil%20Leaks/) | The dye test, and how rear seal oil differs from oil that runs down. [An owner list](https://www.cherokeeforum.com/f2/common-4-0-oil-leak-points-126890/) says to start at the top. |
| `xj-cooling-fans` | 1991-2001 4.0 | [page](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Radiator%20Cooling%20Fan/Fan%20Clutch/Testing%20and%20Inspection/) | The five-turn spin test. [An owner thread](https://www.cherokeeforum.com/f2/how-electric-fan-supposed-work-227202/) gives the fuse, relay and 12 volt checks on the electric fan. |
| `xj-coolant-refill` | 1991-2001 4.0 | [page](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Service%20and%20Repair/Cooling%20System%20-%20Draining%20and%20Filling/Refilling/) | The fill, the warm-up with the heater on, and the 50/50 mix. |

## Facts from other pages

The [second pass of the fact-check](fact-check-2026-12-21.md#entries-that-landed-the-same-day) added these facts, or corrected what the first source said.

| Entry | Fact | Page |
| --- | --- | --- |
| `xj-crank-position-sensor` | A sensor with two bolts or two nuts gets 14 foot pounds. One with a single bolt gets 60 inch pounds and needs its paper spacer, or it breaks at the first start. | [2000 manual](https://charm.li/Jeep/2000/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Crankshaft%20Position%20Sensor/Service%20and%20Repair/), [1996 manual](https://charm.li/Jeep/1996/Cherokee%204WD%20L6-242%204.0L%20VIN%20S%20MFI/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Crankshaft%20Position%20Sensor/Service%20and%20Repair/) |
| P0303 on a 2000 or 2001, `xj-coil-rail` | Safety recall 02V-104 fits a free shield, because debris on the exhaust manifold near cylinder 3 can catch fire. | [Chrysler recall B06](https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Recalls/Recall%20-%20Intake%20Manifold%20Debris%20Shield/Overview/), [NHTSA](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=02V104000) |
| `xj-thermostat` | P0128 is in no Cherokee code list. A thermostat stuck open sets P0125 or P1281. Spring clamps need their own pliers and safety glasses. | [1999 manual, P1281](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/Code%20Descriptions%20%26%20Possible%20Causes/P1281%20Engine%20Is%20Cold%20Too%20Long/), [1999 manual, thermostat](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Service%20and%20Repair/) |
| `xj-thermostat`, 1987 to 1990 | How to bleed the sealed system through the heater hose. | [1990 manual](https://charm.li/Jeep/1990/Cherokee%204WD%20L6-242%204.0L%20VIN%20L%20FI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Service%20and%20Repair/Cooling%20System%20-%20Draining%20and%20Filling/) |
| `xj-thermostat`, `xj-coolant-refill` | Do not mix ethylene and propylene glycol coolant. The system holds 12 quarts. The overflow bottle is filled before the engine starts. | [Bulletin 07-03-97](https://charm.li/Jeep/1996/Cherokee%204WD%20L6-242%204.0L%20VIN%20S%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20-%20Coolant%20Recommendations/), [2001 capacity](https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Specifications/Capacity%20Specifications/), [1999 refill](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Service%20and%20Repair/Cooling%20System%20-%20Draining%20and%20Filling/Refilling/) |
| `xj-neutral-safety-switch` | The washers and the nut go back at 61 inch pounds, the neutral line meets the groove in the shaft, and the bolt gets 9 foot pounds. The three-speed 30RH has another switch, which does not open. | [1999 manual](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Starting%20and%20Charging/Starting%20System/Neutral%20Safety%20Switch/Service%20and%20Repair/), [1996 manual, 30RH](https://charm.li/Jeep/1996/Cherokee%204WD%20L6-242%204.0L%20VIN%20S%20MFI/Repair%20and%20Diagnosis/Starting%20and%20Charging/Starting%20System/Neutral%20Safety%20Switch/Service%20and%20Repair/30RH/) |
| `xj-throttle-body-idle-valve` | P0505 is an electrical fault in the idle valve, and P0506 is in no Cherokee code list. The valve of a 1991 gets 20 inch pounds. The set screw on the throttle body never moves. New software cures two stalls on a 1999 built before December 18, 1998. | [1999 manual, P0505](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/Code%20Descriptions%20%26%20Possible%20Causes/P0505%20Idle%20Air%20Control%20Motor%20Circuits/), [1991 manual](https://charm.li/Jeep/1991/Cherokee%204WD%20L6-242%204.0L%20VIN%20S%20MFI/Repair%20and%20Diagnosis/Powertrain%20Management/Fuel%20Delivery%20and%20Air%20Induction/Idle%20Speed%2FThrottle%20Actuator%20-%20Electronic/Service%20and%20Repair/), [1999 throttle body](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Powertrain%20Management/Fuel%20Delivery%20and%20Air%20Induction/Throttle%20Body/Service%20and%20Repair/), [18-36-98](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/PCM%20-%20Start%20and%20Stall%2C%20Idle%20Undershoot%2FLost%20IAC%20Steps/), [18-46-98](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Idle%20Undershoot%2FDriveway%20Die%20Out/) |
| `xj-oil-filter-adapter` | The bolt gets 50 foot pounds. The 1987 to 1996 tables print 50 with no unit, and the 2001 table prints the unit. | [1996 table](https://charm.li/Jeep/1996/Cherokee%204WD%20L6-242%204.0L%20VIN%20S%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Engine%20Lubrication/Oil%20Filter%20Adapter/Specifications/), [2001 table](https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Engine%20Lubrication/Oil%20Filter%20Adapter/Specifications/) |
| `xj-cooling-fans` | A small oil stain on the fan clutch is normal. On a 2000 or 2001 the air conditioning alone may not start the electric fan. The fan has two fuses. | [1999 clutch test](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Radiator%20Cooling%20Fan/Fan%20Clutch/Testing%20and%20Inspection/), [2001 fan](https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Radiator%20Cooling%20Fan/Radiator%20Cooling%20Fan%20Motor/Description%20and%20Operation/), [1999 fuses](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Radiator%20Cooling%20Fan/Testing%20and%20Inspection/) |
| P0133 and P1195 | The 2000 and 2001 have two cast iron manifolds without welds, so the report about cracked welds now stops at 1999. | [2000 manual](https://charm.li/Jeep/2000/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Description%20and%20Operation/Exhaust%20Manifold/) |
| P0705 and P1899 | The factory manual ties both codes to the neutral safety switch. The owner pages name no code. | [1999 manual, P1899](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/Code%20Descriptions%20%26%20Possible%20Causes/P1899%20Park%2FNeutral%20Switch%20Stuck%20In%20Park%20or%20Gear/), [1999 manual, P0705](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0705/) |
| P0303, bulletin 18-031-03 | The sleeve is cut in two, injector 3 is turned to 2 o'clock, and fuel with a lot of ethanol makes the misfire worse. | The bulletin linked above |

No entry names emissions recalls 8061 and 8062, which replaced the spark plugs of about 2,900 Cherokees and Wranglers of 1999 built up to August 12, 1998. Plugs that old are due for a change anyway. See [Chrysler's notice](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Recalls/Emissions/Recall%20-%20Spark%20Plugs/Overview/). Otto's recall lookup misses both, because it reads NHTSA, which does not list emissions recalls.

## Left out

| Item | Why |
| --- | --- |
| 602322, 6092295, 616722 (spark knock) | They name no trouble code, so no read would bring them up. |
| 602327 and 603108, bulletin 11-07-98 (exhaust manifold studs) | The outer studs break. The summary names no code. |
| 603112, 603141, 603150 (1999 stall and idle) | Software fixes that name no code. The throttle body guide names bulletins 18-36-98 and 18-46-98, because an owner picks a guide by symptom. |
| [18-013-01](https://charm.li/Jeep/2000/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/PCM%20-%20Rough%20Engine%20Idle%2FMIL%20ON/), NHTSA 620067, and [18-010-01](https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Rough%20Idle%2FMIL%20ON/) (cold rough idle, 2000 and 2001) | Software fixes that name no code. |
| 606347 and 603137 (start and stall, flooding) | They name no code. |
| 600344, bulletin 18-08-98 (1996-1997 throttle sensor) | The fault is that P0123 may not set, so no read would show it. |
| [18-12-99](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Leak%20Detection%20Pump%20-%20Monitor%20Test/), NHTSA 607298 | It explains a dealer scan tool test. |
| 609988, bulletin 18-01-00 (leak detection pump) | The text was not found, and the summary gives no cause and no fix. |
| [18-009-01](https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/EVAP%20System%20-%20Leak%20Detection%20Pump%20Operation/Overview/) (2001 leak detection pump) | It explains how the pump works, with no fault. |
| 6089747 and 610645 (2000 converter monitor) | The computer may fail to set a code. There is nothing to read. |
| 6089148 (1998 pump solenoid) | The summary says only that the code matures at the wrong time. |
| 51278, 635683, 10191460 | Wiring repair kits, a fuel cap tether, and a remanufactured valve body notice with no code. |

These candidates were dropped.

- P1682 from worn alternator brushes. It was one owner's story, and it fits any car. The maker code playbook covers it.
- P0715 from a broken valve body cap. It was one owner's story.
- P1391 cured by turning the distributor on a 1998. The factory manual says the distributor does not adjust.
- A resistance test for the coil rail. Owners dispute the numbers.
- Blown oxygen sensor fuse threads. None ended with a confirmed fix, and bulletin 18-09-99 covers the 1999.
- A plug how-to that gives 12 foot pounds. The factory manual says 26 to 30.

## Gaps

- Flash codes on the check engine light of a 1991 to 1996 XJ. No page that was read gives the steps. The 2000 manual says that car has no key method.
- The 2.5 four-cylinder has no report or guide of its own.
- A failed coil rail has no resolved owner report. The guide uses the factory's cylinder pairs instead.
- No source was read for a valve cover gasket job, the crankcase vent hoses, or oxygen sensor replacement on the XJ.
- P0715, P0720, P0740 and P0750 on the AW4 use the general transmission playbooks.
