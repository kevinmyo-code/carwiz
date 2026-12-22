# Nissan S13 and 240SX coverage

This page records what Otto knows about the Nissan S13, sold as the 240SX, the Silvia and the 180SX, and about the S14 240SX that followed it. It lists each source, what the source confirmed, what was left out, and the gaps. Written 2026-12-21. No car on this page has been connected to Otto yet.

An ELM327 adapter cannot read an S13, because it speaks Nissan's older Consult protocol. The S13 therefore gets guides and a leak map. The S14 240SX sold in the US speaks OBD-II from 1996, and the 1995 manual already lists generic scan tool steps, so the code entries belong to the S14.

The bulletins and owner reports are in `NissanVariants.kt`, the maker codes in `NissanPlaybooks.kt`, the leak map in `NissanLeakMaps.kt`, the guides in `NissanRepairGuides.kt`, and the code titles in `shared/obd/dtc/checked/nissan.csv`. See [playbook variants](playbook-variants.md), [repair guides](repair-guides.md) and [maker codes](maker-codes.md) for the rules.

## What each car got

| Car | Engine | Codes | Leak map | Guides |
| --- | --- | --- | --- | --- |
| 240SX 1989-1990 | KA24E | None | None | Flash codes, timing, chain rattle |
| 240SX 1991-1994 | KA24DE | None | KA24DE | Flash codes, timing, throttle sensor, idle air valve, thermostat, fuel filter, upper chain guides |
| Silvia 1991-1993, 180SX 1991-1998, or a 240SX with a 2.0 swap | SR20DET or SR20DE | None | None | Flash codes, timing, coolant bleed |
| 240SX 1995-1998 | KA24DE | 10 bulletin entries and 1 owner report | None | Upper chain guides |

The guides match on the engine size, so Otto offers them only when the size is known. That keeps a 240SX with an SR20 swap from getting numbers for the KA24. The names "S13", "Silvia S13" and similar spellings also match, because a person types the name of an imported car.

## Bulletins

NHTSA holds no PDF for any of these. The full text was read on the factory manual copies at charm.li, and each number links to it.

| Number | NHTSA id | Codes | Years | What the text says |
| --- | --- | --- | --- | --- |
| [NTB97-025](https://charm.li/Nissan-Datsun/1997/240SX%20Coupe%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/MIL%20ON%20-%20P0300%20%28Multi-Cylinder%20Misfire%29/) | 52161 | P0300 | 1997 | No felt roughness and no cause found: the engine computer. |
| [NTB97-059A](https://charm.li/Nissan-Datsun/1997/240SX%20Coupe%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/MIL%20ON%20-%20DTC%20P0100%20%28Mass%20Air%20Flow%20Sensor%29/) | 601731 | P0100 | 1997 | Freeze frame below 700 rpm and no cause found: the engine computer. |
| [NTB97-078A](https://charm.li/Nissan-Datsun/1997/240SX%20Coupe%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/MIL%20ON%20-%20DTC%20P0440%2CP0443%2CP0446%2CP0450%2FP1445%20%28EVAP%20System%29/Overview/) | 600628 | P0440, P0443, P0446, P0450, P1445 | 1996-1997 | Water in the vapor system. Fit the water separator kit. The text read is the amended NTB97-078A, and the NHTSA id is the first issue's. |
| [NTB98-029A](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/MIL%20ON%20-%20Multiple%20EVAP%20System%20DTCs/) | 601728 | P0443, P0446, P0450, P1445 for 1996-1997. P0450, P1444, P1446, P1493 for 1998 | 1996-1998 | Insect nests in the vapor hoses. It replaced NTB98-029, NHTSA 600973. |
| [NTB97-027](https://charm.li/Nissan-Datsun/1997/240SX%20Coupe%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/MIL%20ON%20-%20DTC%20P0450%2CP0443%2CP0446%20%28EVAP%20System%29/) | None found | P0443, P0446, P0450 | 1996-1997 | The vapor pressure sensor. A shop tests the sensor and its wiring first. |
| [NTB98-024a](https://charm.li/Nissan-Datsun/1996/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/MIL%20ON%20-%20DTC%20P0120%2C%20P0510%2C%20P0731-32-33%20%28TPS%20Codes%29/) | 602818 | P0120, P0510, P0731, P0732, P0733 | 1995-1996 automatic | The throttle sensor's resting voltage rises. |
| [NTB97-028](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/MIL%20ON%20-%20DTC%20P0731%2CP0732%2CP0733%20%28A%2FT%20Signals%29%20No%20Symptoms/) | 52171 | P0731, P0732, P0733 | 1996 on, automatic | The throttle sensor passes 1.0 volt on a coast. |
| [NTB02-033](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Emissions%20System%20-%20MIL%20ON%2FDTC%20P1491%20%28EVAP%29%20Stored/) | None found | P1491 | 1998 on | A valve fitted upside down, then a leaking purge volume valve. |
| [NTB95-050](https://charm.li/Nissan-Datsun/1995/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/MIL%20ON%20-%20DTC%20P1336%20%28Crankshaft%20Position%20Sensor%29/) | None found | P1336 | 1995 | Electrical noise in the crank sensor wire. |

The bulletins for P0120 and P0731 to P0733 cover the automatic. Otto does not know the gearbox, so the words say it.

## Owner reports and the leak map

| Entry | Cars | Source | What it confirmed |
| --- | --- | --- | --- |
| P0300 to P0304, distributor cap | 240SX 1995-1998 | [Cap seal hint](https://forums.nicoclub.com/idle-issue-helpful-hint-t202128.html), [misfire thread](https://forums.nicoclub.com/chaotic-misfires-on-random-cylinders-ka24de-t588652.html) | Dirt and damp past the cap seal on a 1995, and a cap and rotor that cured random misfires on a 1991. |
| KA24DE leak map | 240SX 1991-1994 | [NICOclub manifold guide](https://www.nicoclub.com/?p=4862), [vacuum leak thread](https://forums.nicoclub.com/vacuum-leak-issue-t171446.html) | The canister line, the PCV port, the idle valve hose, the small tubes and the gaskets. The thread confirms a PCV hose that came off. It suggests the pinch test, but nobody there reports a result. |

The gasket spot uses a water mist, not carb cleaner, because carb cleaner catches fire easily on a hot engine. The mist check is general practice, not a step from either page.

## Maker codes

The checked titles come from [the 1998 240SX code index](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/Powertrain%20Control%20Systems/). P1441 comes from the 1996 table and P1445 from the 1997 chart, because the 1998 car dropped both. Nissan reused P1441: NHTSA communications 613970 and 616765, about the 2001 Pathfinder, call it "EVAP very small leak", so its title and playbook name both faults. The gas cap in that playbook is general knowledge. The causes in `NissanPlaybooks.kt` follow the 1997 and 1998 charts and the bulletins above. The costs are estimates, as in the other playbooks. No page was read for them.

P1900 has no checked title. The 1996 and 1997 manuals use it for engine overheating but say that only Nissan's own tool shows it. The public list calls it a turbine speed sensor.

The public list's Nissan rows also hold codes that look like another maker's. None of them is in the 240SX tables. This is a judgment from the wording, not from a Nissan document, so the rows still stand.

| Codes | Whose they look like |
| --- | --- |
| P1106 to P1108, P1121, P1122, P1128, P1129, P1162 to P1169 | Honda pressure, throttle and oxygen sensor codes. The public list also gives P1165 and P1168 a Nissan meaning. |
| P1201 to P1206, P1300 to P1306 | Honda misfire codes |
| P1253, P1259, P1279 | Honda VTEC codes |
| P1297, P1298 | Honda electrical load detector |
| P1316 to P1319, P1324 | Honda spark plug voltage and knock sensor codes |
| P1359 to P1387 | Honda crank, TDC and cylinder sensor codes |
| P1456, P1457, P1459, P1498, P1508, P1519 | Honda vapor, EGR lift and idle valve codes. P1491 mixes both makers, and its checked title now fixes that. |
| P1607, P1608, P1655 to P1697 | Honda computer, transmission and traction control lines |
| P1709, P1738, P1739, P1753, P1758, P1768, P1773 | Honda automatic codes |
| P1780 to P1799, P1900, P1901 | They look like Ford or Mazda automatic codes |

## Guides

| Guide | Cars | Source | What it confirmed |
| --- | --- | --- | --- |
| `s13-ka24e-flash-codes` | 1989-1990 240SX | [page](https://charm.li/Nissan-Datsun/1989/240SX%20L4-2389cc%202.4L%20SOHC%20MFI%20%28KA24E%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Reading%20and%20Clearing%20Diagnostic%20Trouble%20Codes/Reading%20Diagnostic%20Trouble%20Codes/Mode%20III%20%28Stored%20Codes%20Test%29/After%20Engine%20KA24-012039/) | The two lamps, the mode steps, the code list and how to erase. |
| `s13-ka24de-flash-codes` | 1991-1994 240SX | [page](https://charm.li/Nissan-Datsun/1991/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Reading%20and%20Clearing%20Diagnostic%20Trouble%20Codes/Reading%20Diagnostic%20Trouble%20Codes/) | The one lamp, the flash lengths, the mode steps and how to erase. |
| `s13-sr20-flash-codes` | SR20 cars | [page](https://zilviabackupstatic.blob.core.windows.net/$web/zilviaarchive/zilvia.net/f/archive/index.php/t-145164.html) | The key and screw steps, long and short flashes, and the code list. An owner post, not a manual. The place of the computer is general knowledge. |
| `s13-ka24de-ignition-timing` | 1991-1994 240SX | [page](https://charm.li/Nissan-Datsun/1991/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Ignition%20Timing/Adjustments/) | 20 degrees, give or take 2, with the throttle sensor unplugged, and 650 rpm. |
| `s13-ka24e-ignition-timing` | 1989-1990 240SX | [page](https://charm.li/Nissan-Datsun/1989/240SX%20L4-2389cc%202.4L%20SOHC%20MFI%20%28KA24E%29/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Ignition%20Timing/Adjustments/) | 15 degrees, give or take 2, with 700 rpm unplugged and 750 rpm after. |
| `s13-sr20det-ignition-timing` | SR20 cars | [page](https://forums.nicoclub.com/checking-your-sr-timing-t59684.html) | The test lead, the second mark, and the 12 millimeter bolts. [FR Sport](https://frsport.com/blogs/tech-articles/how-to-set-crank-angle-sensor-cas-timing-on-the-sr20det-engine) also gives 15 degrees. |
| `s13-ka24e-chain-rattle` | 1989-1990 240SX | [page](https://charm.li/Nissan-Datsun/1989/240SX%20L4-2389cc%202.4L%20SOHC%20MFI%20%28KA24E%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Rattle%20or%20Knock%2FPoor%20Performance%2C%20Hard%2FNo%20Start/) | NTB95-027, NHTSA 39921: a broken guide, its signs, and the steel-backed part with new bolts. The 1989 campaign text on the same site gives the damage warning and the size of the job. |
| `s13-ka24de-throttle-position-sensor` | 1991-1994 240SX | [page](https://charm.li/Nissan-Datsun/1991/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Throttle%20Position%20Sensor/Adjustments/) | 0.45 to 0.55 volts at a warm idle, and the unplug and replug step. The same manual's basic inspection gives about 0.4 to 0.5 volts, so the guide aims for 0.45 to 0.5, which fits both. |
| `s13-ka24de-idle-air-valve` | 1991-1994 240SX | [page](https://forums.nicoclub.com/iacv-aac-cleaning-and-testing-tutorial-t251133.html) | The place, the bolts, 10 ohms, and the unplug test, on a 1991 car. The factory manual agrees on the 10 ohms. |
| `s13-ka24de-thermostat` | 1991-1994 240SX | [page](https://charm.li/Nissan-Datsun/1991/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Service%20and%20Repair/) | The order of work and the liquid gasket. The manual's cooling pages give 170 degrees and the cap-off warm-up. |
| `s13-ka24de-fuel-filter` | 1991-1994 240SX | [page](https://charm.li/Nissan-Datsun/1991/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Maintenance/Filters/Fuel%20Filter/Fuel%20Pressure%20Release/Service%20and%20Repair/) | The pressure release. The swap itself is general practice. |
| `ka24de-upper-chain-guides` | 1991-1998 240SX | [page](https://www.nicoclub.com/?p=4833) | The steps, on a 1996 car. Its valve cover torque of 7 to 10 foot pounds is higher than Nissan's. NTB98-092 gives the warning about turning the crank and cams apart. |
| `s13-sr20det-coolant-bleed` | SR20 cars | [page](https://forums.nicoclub.com/bleeding-cooling-system-on-a-sr20-t383595.html) | The bleeder bolt and the cap-off warm-up. |

The author of the upper chain guide page says that Nissan calls those guides unnecessary, and NTB98-092 agrees. The page removes them, and so does Otto's guide, which keeps the lower guide and has the user check the oil pressure first.

## Facts from other pages

The [second pass of the fact-check](fact-check-2026-12-21.md#entries-that-landed-the-same-day) added these facts, or corrected what the first source said.

| Entry | Fact | Page |
| --- | --- | --- |
| `s13-sr20det-coolant-bleed` | The bleeder is a 10 millimeter bolt on top of the water neck, at the front of the engine. It stays in its threads, and it opens only on a cold engine. | [Owner photo](https://forums.nicoclub.com/coolant-bleeder-screw-pic-t53586.html), [another owner](https://forums.nicoclub.com/how-to-bleed-coolant-system-t249588.html). No factory page was found. |
| `ka24de-upper-chain-guides` | Nissan dropped both upper guides and tells shops to throw them away. The chain can jump a tooth while the cover is off. The head gasket edge and the half moon plugs get sealant. The sprocket cover takes three kinds of bolt. The valve cover bolts get 69 to 95 inch pounds, from the middle out. | [NTB98-092](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20-%20New%20Timing%20Chain%2FFront%20Cover%20Service%20Procedure/Service%20Procedure/Installation%20of%20Upper%20Timing%20Chain/), [sprocket cover torques](https://charm.li/Nissan-Datsun/1991/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Engine/Camshaft%20Gear%2FSprocket/), [valve cover torque](https://charm.li/Nissan-Datsun/1991/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Cylinder%20Head%20Assembly/Locations/) |
| `s13-ka24de-thermostat` | The jiggle valve goes at the top. The housing goes on within 5 minutes, and the coolant waits 30 minutes. A 190 degree thermostat can make the engine overheat and knock. | [1998 manual](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Service%20and%20Repair/), [gasket times](https://charm.li/Nissan-Datsun/1997/240SX%20Coupe%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Service%20Precautions/Vehicle%20Damage%20Warnings/Liquid%20Gasket%20Application%20Procedure/), [NTB94-020](https://charm.li/Nissan-Datsun/1991/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/A%2FC%20-%20Heater%20Performance%20Improvements%2C%20Thermostats/) |
| `s13-ka24e-chain-rattle` | The valve cover bolts get 3 to 6 foot pounds. In 1989 and 1990 Nissan replaced the guide free on early 1989 cars, hatchbacks up to VIN 017071 and coupes up to 013885. Whether a dealer still does was not checked. | [Torque](https://charm.li/Nissan-Datsun/1989/240SX%20L4-2389cc%202.4L%20SOHC%20MFI%20%28KA24E%29/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Engine/Cylinder%20Head%20Assembly/Valve%20Cover/), [campaign](https://charm.li/Nissan-Datsun/1989/240SX%20L4-2389cc%202.4L%20SOHC%20MFI%20%28KA24E%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Recalls/Generals/Campaign%20-%20Timing%20Chain%20Guide%20Replacement/), [VIN range](https://charm.li/Nissan-Datsun/1989/240SX%20L4-2389cc%202.4L%20SOHC%20MFI%20%28KA24E%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Recalls/Generals/Campaign%20-%20Timing%20Chain%20Inspection%2C%20VIN%20Expansion/) |
| `s13-ka24e-ignition-timing` | A manual car above engine KA24-012039 idles at 650 rpm with the sensor unplugged, not 700. The marks are 5 degrees apart. | [Idle speed](https://charm.li/Nissan-Datsun/1989/240SX%20L4-2389cc%202.4L%20SOHC%20MFI%20%28KA24E%29/Repair%20and%20Diagnosis/Powertrain%20Management/Fuel%20Delivery%20and%20Air%20Induction/Idle%20Speed/Adjustments/After%20Engine%20KA24-012039/) |
| `s13-ka24de-ignition-timing` | The timing is set before the idle. The engine idles near 700 rpm once the sensor is plugged back in. | [1991 manual](https://charm.li/Nissan-Datsun/1991/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Ignition%20Timing/Adjustments/) |
| `s13-sr20det-ignition-timing`, `s13-sr20-flash-codes` | 15 degrees, give or take 2, and an idle near 750 rpm. The screw stays turned for 2 seconds. Both come from the related SR20DE. | [1993 Sentra timing](https://charm.li/Nissan-Datsun/1993/Sentra%20L4-1998cc%202.0L%20DOHC%20MFI%20%28SR20DE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Ignition%20Timing/Adjustments/), [1993 Sentra codes](https://charm.li/Nissan-Datsun/1993/Sentra%20L4-1998cc%202.0L%20DOHC%20MFI%20%28SR20DE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Reading%20and%20Clearing%20Diagnostic%20Trouble%20Codes/Reading%20Diagnostic%20Trouble%20Codes/Without%20Scan%20Tool/) |
| The three flash code guides | Code 45 means any rich mixture, not only a leaking injector. Codes 32, 35 and 45 are for California cars. When 11 and 21 show together, 11 comes first. | [NTB95-021](https://charm.li/Nissan-Datsun/1991/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/MIL%20ON%20-%20DTC%2045%20%28Injector%20Leak%29/Overview/), [1993 chart](https://charm.li/Nissan-Datsun/1993/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Reading%20and%20Clearing%20Diagnostic%20Trouble%20Codes/Reading%20Diagnostic%20Trouble%20Codes/) |
| P1401 and P1402 | P1401 is first a wiring or sensor fault. P1402 means too much exhaust gas flows, so an open valve comes first. Nissan also tests the back pressure valve (EGRC-BPT). They have separate playbooks now. | [P1401](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1401/), [P1402](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1402/) |
| P1447 and P1706 | A stored P0510 comes before P1447. P1706 on a manual car is the neutral switch on the gearbox. | [P1447](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1447/), [P1706](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1706/) |
| P1444, P1445, P1492, P1493 | Charcoal in the hose means a new canister and clean vapor lines. | [NTB00-085](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/EVAP%20Canister%20-%20Charcoal%20Leakage/Overview/) |
| P0300 to P0304 | On the 1995 car, cleaning the cap seal alone cured the misfire, and a new cap had not. | [Cap seal thread](https://forums.nicoclub.com/idle-issue-helpful-hint-t202128.html) |

## Left out

| Item | Why |
| --- | --- |
| 605769 (1997 P0100) | The same fault as NTB97-059A. |
| 604788, bulletin NTB99-019 | It changes a manual procedure and gives no fault. |
| 632164, bulletin NTB99-053B (throttle sensor setting) | The text was not read, and the summary gives no numbers. |
| 39741 (1995 loose connections) | The summary names no code and no part. |
| 52100, bulletin NTB97-019 (cracked front exhaust tube, 1995-1996) | It is a noise, with no code. |
| [NTB00-085](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/EVAP%20Canister%20-%20Charcoal%20Leakage/Overview/) (charcoal in the vapor lines) | It names no code. The purge valve playbook tells the user to look for charcoal. |
| [NTB00-060](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/EVAP%20Vent%20Control%20Valve%20-%20DTC%27S%20Stored%20in%20Memory/) (vent valve test) | Its code list is a picture that was not read. |
| [NTB98-019A](https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/EVAP%20Canister%20-%20Must%20Match%20Vent%20Control%20Valve/) (matching canister and valve) | It is about ordering parts. |
| 1989-1990 bulletins on idle, oil leaks, sulfur smell and codes 32 and 45 | An S13 cannot be read, so no code would bring them up. |

These candidates were dropped.

- The airflow meter solder repair. The three guides that were read are for the Infiniti Q45.
- A leak map for the SR20DET. The three threads that were read end with no confirmed leak.
- SR20DET rocker arms that come off at high revs. [MotoIQ](https://motoiq.com/5-performance-car-engines-that-suck/4) and [High Performance Academy](https://hpacademy.com/blog/everything-you-need-to-know-about-the-sr20det) both describe it, but neither gives a test, and no guide was found.
- The SR20DET idle air valve. [The guide that was read](https://forums.nicoclub.com/diy-sr20det-redtop-iacv-removal-pic-heavy-t369842.html) takes the intake manifold off, which is too much for a voice walk-through.

## Gaps

- The S13 tables have no source for SR20DET coil packs, igniter, boost leaks, or injector seals.
- Flash codes for the SR20 come from one forum post. A factory page would be better. The CA18DET, in early Silvias and 180SXs, uses two lamps, as [an owner page](https://forums.nicoclub.com/reading-the-fault-codes-on-your-ca18det-180sx-silvia-ecu-t270584.html) shows, and has no guide.
- The KA24E has no throttle sensor, idle valve or thermostat guide.
- The S14 has no leak map, because the pages read are about the S13 manifold.
- `RepairKind` has no kind for a relay, an alternator or a battery, so those causes are filed as Other.
