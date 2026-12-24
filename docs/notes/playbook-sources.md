# Playbook sources

Sourced facts for Otto's checked code playbooks. All pages were fetched on 2026-12-17. Figures are quoted as each page states them, in USD, for a generic US car. No make-specific variants are included. Cause lists on most pages are not ranked by the publisher, so the ranking here follows page order, with "most common" only where a page says so.

Short names for sources:

- RP = RepairPal code page, `https://repairpal.com/OBD-II-Code-<code>`
- RPE = RepairPal estimator, `https://repairpal.com/estimator/<repair>-cost`
- AN = AutoNation Mobile Service (formerly RepairSmith), `https://www.autonationmobileservice.com/i/estimates/trouble-codes/<code>`
- YM = YourMechanic code article
- JERRY = `https://getjerry.com/car-repair/<code-slug>`
- IDX = Identifix blog

## A. P0300 random or multiple misfire

Causes, in order:

1. Worn spark plugs, failing ignition coils or wires (IDX top cause 1; KBB calls plugs the most common; JERRY says plugs are the most common cause).
2. Vacuum or intake leaks that lean the mixture (IDX top cause 2; RP lists vacuum leaks).
3. Low fuel pressure or faulty injectors (IDX top cause 3).
4. Sensors: MAF, crank, cam (RP, IDX, AN).
5. Mechanical: low compression, head gasket, valves, EGR, exhaust restriction (RP, IDX, AN).

First steps:

- Record freeze frame, then check per-cylinder misfire counters (RP, IDX).
- Check long-term fuel trim. RP says healthy is roughly 1 to 3 percent, and over 10 percent on one bank suggests a vacuum leak. IDX says trims that are strongly positive at idle and improve as RPM rises point to unmetered air.
- Inspect plugs and coils, swap a coil to another cylinder (IDX, O'Reilly).
- Then test fuel pressure, smoke test for leaks, then compression (RP: within 10 percent of each other, at least 120 psi; idle vacuum at least 17 inHg and steady).

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| Diagnosis, about 1 hour | 75 to 150 | JERRY |
| Check engine diagnostic fee | 169.99 (Ford, Toyota), 184.99 (BMW), 50.00 credit toward repair | YM |
| Ignition coil, parts and labor | 60 to 350 | AN |
| Ignition coil, average | 238 to 320 (labor 74 to 109, parts 164 to 211) | RPE |
| Spark plugs, parts and labor | 100 to 400 (AN), 250 to 900 (JERRY), 288 to 399 (RPE) | AN, JERRY, RPE |
| Fuel injector | 335 to 2,000 | AN |
| Fuel pump | 1,100 to 1,300 | AN |

Settled range: 75 to 150 diagnosis, 100 to 400 for plugs or coils, up to about 2,000 for injectors.

Sources: https://repairpal.com/OBD-II-Code-P0300, https://www.identifix.com/blogs/p0300-code-the-guide-to-diagnostics-and-repair/, https://www.oreillyauto.com/how-to-hub/check-engine-light-code-p0300-random-or-multiple-cylinder-misfire-detected, https://www.kbb.com/obd-ii/p0300, https://getjerry.com/car-repair/p-zero-three-zero-zero-engine-code, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0300, https://yourmechanic.com/article/p0300-obd-ii-trouble-code-random-multiple-cylinder-misfire-detected-by-jamahl-walker, https://repairpal.com/estimator/ignition-coil-replacement-cost, https://repairpal.com/estimator/spark-plug-replacement-cost

## B. P0301 to P0312 single-cylinder misfire

Causes, in order (AN, YM):

1. Spark plug or plug wire on that cylinder.
2. Ignition coil on that cylinder.
3. Fuel injector on that cylinder.
4. Low compression (valves, rings, head gasket).
5. Less common: vacuum leak near that runner, ignition timing, low fuel pressure, sensors, PCM.

Coil swap test (YM, O'Reilly, IDX):

1. Move the coil (or plug wire) from the misfiring cylinder to another cylinder.
2. Clear codes and run the engine under the same conditions.
3. If the code follows the coil to the new cylinder, replace that coil. If it stays, swap or inspect the plug, then test the injector, then compression.

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| Spark plug, parts only | 6 to 30 each | AN |
| Ignition coil, parts only | 35 to 300 each | AN |
| Ignition coil, average, parts and labor | 238 to 320 | RPE |
| Spark plugs, parts and labor | 288 to 399 | RPE |
| Fuel injector, parts only | 35 to 1,600 | AN |
| Compression test | 141 to 178 | AN |
| Diagnosis | 75 to 150 | JERRY (P0300 page) |

Settled range: 240 to 320 for one coil at a shop, 290 to 400 for a plug set, 140 to 180 for a compression test.

Sources: https://www.yourmechanic.com/article/p0301-obd-ii-trouble-code-cylinder-1-misfire-detected-by-jamahl-walker, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0301, https://www.oreillyauto.com/how-to-hub/check-engine-light-code-p0300-random-or-multiple-cylinder-misfire-detected, https://www.identifix.com/blogs/p0300-code-the-guide-to-diagnostics-and-repair/, https://repairpal.com/estimator/ignition-coil-replacement-cost, https://repairpal.com/estimator/spark-plug-replacement-cost

## C. P0455 and P0457 large leak or fuel cap loose

P0457 is the fuel cap loose or off variant. No fetched page covers P0457 on its own, so it is treated as the same family as P0455 with the cap as the first suspect (inference).

Causes, in RP order for P0455:

1. Missing, loose, or damaged fuel cap.
2. Damaged filler neck.
3. Torn or punctured EVAP hoses.
4. Fuel tank sending unit gasket or seal.
5. Split canister.
6. Vent or purge valve stuck open.
7. Damaged tank, or tank pressure sensor.

First steps (RP, AN, YM):

- Check the cap is present, undamaged, and tight. Clear the code and see if it returns.
- Inspect hoses, canister, and filler neck.
- Smoke test. RP says close the vent valve during the test and watch the tank pressure sensor rise.
- Confirm purge and vent valves hold vacuum for 30 to 60 seconds.
- YM says the tank should be 1/4 to 3/4 full for accurate testing.

Cost (USD), AN P0455 page:

| Item | Range |
| --- | --- |
| Diagnostic check | 60 to 100 |
| Gas cap | 20 to 60 |
| Vent valve or purge solenoid | 150 to 300 |
| Charcoal canister | 400 to 510 |
| Fuel filler neck | 60 to 700 |
| Overall | 20 to 700 |

YM says the cap is usually under 30 and a purge valve is "several hundred dollars". The AN P0446 page lists filler neck and tank at 700 to 2,500, which conflicts with the 60 to 700 above.

Settled range: 20 to 60 for a cap, 150 to 300 for a valve, 400 to 510 for a canister, 700 to 2,500 for tank or neck work.

Sources: https://repairpal.com/OBD-II-Code-P0455, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0455, https://www.yourmechanic.com/article/p0455-obd-ii-trouble-code-system-gross-leak-evaporative-emission-by-john-nelson, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0446

## D. P0442 and P0456 small and very small leak

Causes, in RP and JERRY order:

1. Fuel cap not sealing, or the wrong cap (JERRY: most common).
2. Damaged filler neck.
3. Small hose or canister tear or split.
4. Sending unit gasket or seal.
5. Vent or purge valve.
6. Tank pressure sensor or leak detection pump.
7. Loose clamps or hardened o-rings (RP).

First steps (RP, AN, JERRY):

- Fix related codes first (RP names P0446, P0443, P0451, P0452).
- Tighten or replace the cap, clear the code, drive, and recheck.
- Inspect hoses near the air box and the canister.
- Check valves hold vacuum, then smoke test. Small leaks often need the smoke test.

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| Diagnosis | 75 to 150 | JERRY |
| Gas cap | 20 to 40 (JERRY), 20 to 60 (AN) | JERRY, AN |
| Hose clamp | 5 | AN |
| Canister vent valve | 20 to 50 (parts) | AN |
| Purge valve | 15 to 500 (parts, as listed) | AN |
| Charcoal canister | 200 to 500 (JERRY), 200 to 400 (AN P0442) | JERRY, AN |
| Overall EVAP repair | parts 50 to 600 plus labor 75 to 150 | AN P0442 |
| Typical small leak repair | 100 to 600 | AN P0456 |

Settled range: 20 to 60 for a cap, 100 to 600 for most small leak repairs, 200 to 500 for a canister.

Sources: https://repairpal.com/OBD-II-Code-P0442, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0442, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0456, https://getjerry.com/car-repair/p-zero-four-four-two-engine-code

## E. P0440 and P0441 EVAP malfunction and incorrect purge flow

Causes:

- P0440 (RP order): missing or damaged cap, filler neck, torn hoses, sending unit seal, split canister, vent or purge valve, damaged tank. RP warns the cap, purge valve, and vent valve are commonly misdiagnosed.
- P0441 (RP, AN): purge valve stuck open or closed, purge solenoid wiring, clogged or leaking purge line or hose, canister, tank pressure sensor, PCM (rare).

First steps (RP, AN):

- Read other EVAP codes and freeze frame.
- Check the cap, clear, and recheck.
- Check live fuel tank pressure data.
- Test purge and vent valves hold vacuum 30 to 60 seconds. Test purge solenoid voltage and command.
- Smoke test.

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| P0440 overall | 20 to 2,500 | AN |
| Gas cap | 10 to 100 | AN |
| EVAP line | 50 to 100 | AN |
| Vent valve | 160 to 220 | AN |
| Purge valve | 180 to 320 or more | AN |
| Tank pressure sensor | 265 to 380 | AN |
| Canister | 470 to 520 | AN |
| P0441 purge valve, parts only | 15 to 130 | AN |
| P0441 purge wiring harness, parts | 30 to 300 | AN |
| P0441 PCM reprogram | 80 to 150 | AN |

Settled range: 180 to 320 for a purge valve, 160 to 220 for a vent valve, 265 to 380 for a pressure sensor.

Sources: https://repairpal.com/OBD-II-Code-P0440, https://repairpal.com/OBD-II-Code-P0441, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0440, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0441

## F. P0443 to P0445 purge valve circuit

Causes (RP, AN):

1. Purge valve solenoid failed or shorted.
2. Open or shorted wiring, bad connector, blown fuse.
3. Valve stuck open or closed.
4. ECM or PCM (AN: rare).

First steps (AN):

- Scan, confirm the code, check related codes (P0446, P0449).
- Inspect connector and wiring for corrosion or bent pins.
- Use a multimeter for voltage and ground at the connector. Replace the valve if the circuit is good.
- Check fuses, then confirm the ECM commands the valve, then clear and drive.

Cost (USD), AN P0443:

| Item | Range |
| --- | --- |
| Diagnosis | 50 to 170 |
| EVAP hose or line | 50 to 100 |
| Purge valve, parts and labor | 180 to 320 |
| ECM | 800 to 1,500 |
| Total | 160 to 1,650 |

P0441 page parts-only purge valve is 15 to 130, so labor drives the shop price.

Settled range: 180 to 320 for the common fix. Use 50 to 170 for diagnosis. RP gives no cost, so this group has one cost source.

Sources: https://repairpal.com/OBD-II-Code-P0443, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0443, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0441

## G. P0446 to P0449 vent valve and vent control circuit

Causes:

- P0446 (RP order): missing cap, vent valve, damaged cap, filler neck, torn hose, sending unit seal, canister, tank. AN says the vent valve is the usual culprit but needs diagnosis to confirm, and adds debris blocking the valve and loose connections.
- P0449 (AN order): missing or bad cap, vent solenoid, canister, loose circuit connection, punctured hose, fuel system parts, PCM.

First steps (RP, AN):

- Scan for other EVAP codes, inspect the cap and vent solenoid, hoses, and canister.
- Check valve power and ground. AN P0449 cites about 20 ohms as typical solenoid resistance and says to check the manual.
- Blow compressed air through lines to clear blockage, then smoke test with the vent tube pinched (AN P0446).

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| EVAP vent valve | 160 to 220 | AN P0449, P0440 |
| Purge valve or sensor | 150 to 200 | AN P0446 |
| EVAP hose | 190 to 270 | AN P0449 |
| Wiring | 220 to 320 | AN P0449 |
| Fuel cap | 110 to 120 (P0449), 10 to 100 (P0446) | AN |
| Canister | 460 to 530 (P0449), 501 to 586 (P0446) | AN |
| Tank pressure sensor | 265 to 380 | AN P0446 |
| Filler neck or tank | 700 to 2,500 | AN P0446, P0449 |
| ECM | 800 to 1,500 | AN |

Settled range: 160 to 220 for a vent valve, 460 to 590 for a canister. The two AN pages disagree on cap price, so use 10 to 120.

Sources: https://repairpal.com/OBD-II-Code-P0446, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0446, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0449, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0440

## H. P0450 to P0453 EVAP pressure sensor

Causes (RP P0451 and P0452, same list):

1. Tank sending unit (fuel level sender) defective.
2. Fuel tank damaged.
3. Fuel tank pressure sensor, its wiring, or the PCM.
4. Carbon canister.
5. Canister vent valve (some cases).

RP warns the cap, purge valve, and vent valve are common misdiagnoses.

First steps (RP):

- Record freeze frame. Watch fuel tank pressure on the scan tool and see if it responds.
- Check the sensor wiring for 5 V reference, ground, and signal return.
- Test with a vacuum gauge while the sensor stays connected and watch the data stream.
- If all pass, suspect the PCM.

Cost (USD): AN lists a fuel tank pressure sensor at 265 to 380 (P0440 and P0446 pages). The AN P0441 page lists a vapor or tank pressure sensor at 150 to 170 as parts only. The AN P0450 and P0452 pages are indexes with no data. YM P0450 fetch returned no data.

Settled range: 265 to 380 at a shop. Only one source family gives a total.

Sources: https://repairpal.com/OBD-II-Code-P0451, https://repairpal.com/OBD-II-Code-P0452, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0440, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0446, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0441

## I. P0128 coolant below thermostat regulating temperature

Causes, ranked:

1. Thermostat stuck open or opening early (YM, IDX, JERRY say most common; RP lists it first).
2. Coolant temperature sensor, wiring, or connector (RP, YM, IDX).
3. Low coolant or dirty coolant (RP, IDX).
4. IAT sensor (RP, KBB, AN).
5. Cooling fan stuck on (RP, KBB, O'Reilly).
6. PCM software or failure (Edmunds, AN, rare).
7. Cold weather and short trips (KBB, AN).

First steps:

- Cold, check coolant level and leaks (IDX).
- Hose test (YM, KBB): the radiator hose at the thermostat should stay barely warm, then heat up fast when the thermostat opens. A hose that warms slowly points to a stuck-open thermostat.
- If the hose heats suddenly, compare scan tool ECT with an infrared thermometer (YM). A mismatch points to the sensor. Check the connector first.
- RP procedure: idle with heater off and watch ECT. If it is not in range after 15 minutes, drive 2 to 3 minutes. Then heater on at about 2000 RPM in Park. If ECT falls out of range, suspect the thermostat.
- Do not replace the thermostat before checking the sensor (YM).

Numbers:

| Fact | Figure | Source |
| --- | --- | --- |
| Thermostat starts opening | 180 to 195 F, fully open about 20 F higher | Advance Auto Parts |
| Example thermostat | opens about 185 F (85 C) | Samarins |
| Fully open | 190 to 210 F | eBay Motors blog |
| Thermostat starts opening, Honda | 169 to 176 F (76 to 80 C) on the [1998 Accord 2.3](https://workshop-manuals.com/honda/accord_lx_sedan/l4-2254cc_2.3l_sohc_(vtec)_mfi/engine_cooling_and_exhaust/cooling_system/thermostat_engine_cooling/component_information/specifications/), [2004 Pilot](https://workshop-manuals.com/honda/pilot/v6-3.5l/engine_cooling_and_exhaust/cooling_system/thermostat_engine_cooling/component_information/specifications/), and [2005 TSX](https://workshop-manuals.com/acura/tsx/l4-2.4l/engine_cooling_and_exhaust/cooling_system/thermostat_housing_engine_cooling/component_information/specifications/) | Honda specifications |
| Thermostat starts opening, Toyota | 176 to 183 F (80 to 84 C) on the [2001 Celica 1.8](https://workshop-manuals.com/toyota/celica_gt/l4-1.8l_(1zz-fe)/engine_cooling_and_exhaust/cooling_system/thermostat_engine_cooling/component_information/specifications/) | Toyota specifications |
| Coolant target, BMW N52 | 105 C in normal running, 112 C in economy, 80 to 95 C under load | [BMW training ST501, MSV70](https://archive.org/download/BMWTechnicalTrainingDocuments/ST501%20New%20Engine%20Technology%20(Archive%201)/05_MSV70%20Engine%20Electronics.pdf) |
| Normal warm coolant | 194 to 221 F (90 to 105 C) | Samarins |
| Normal warm coolant | 195 to 220 F (90 to 105 C) | EngineerFix |
| Normal warm coolant | about 200 F | AAA, KBB, YM |
| Operating range, AN | 195 to 220 F (90.5 to 104 C) | AN P0128 |
| ECT target in RP's P0128 procedure | above about 160 to 170 F within 15 minutes | RP P0128 |
| Warm-up to regulated temperature | about 5 to 10 minutes of driving | EngineerFix |
| Warm-up for decent heater output in many new cars | up to 20 to 25 minutes | Samarins |
| RP code set rule | fails on two consecutive startups | RP P0128 |

No single normal range fits every car. A Honda thermostat that opens at 76 to 80 C can hold the coolant under 85 C, and BMW aims for up to 112 C on the N52. Since 2026-12-21 the P0128 advice compares the coolant with the opening temperature of the car's own thermostat. The live test does the same since Kevin's pick on 2026-12-21, with the table below.

#### Thermostat opening temperature by make

On 2026-12-21 the fact-check read the thermostat page of about 600 cars, model years 1996 to 2010, in the factory manuals on charm.li, a public third-party copy. Most of a make's engines fall inside its range here. When a manual gives a range for one engine, the table uses the lower end.

| Make | Starts to open | Read, for example, on |
| --- | --- | --- |
| Honda, Acura | 76 to 80 °C | [2003 Accord 2.4](https://charm.li/Honda/2003/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 76 °C, [2007 Civic 1.8](https://charm.li/Honda/2007/Civic%20L4-1.8L/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 80 °C |
| Subaru | 76 to 80 °C | [2006 Impreza WRX](https://charm.li/Subaru/2006/Impreza%20WRX%20F4-2.5L%20DOHC%20Turbo/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 76 °C, [2006 Outback Sport](https://charm.li/Subaru/2006/Outback%20Sport%20F4-2.5L%20SOHC/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 80 °C |
| Nissan, Infiniti | 76 to 82 °C | [1996 240SX](https://charm.li/Nissan-Datsun/1996/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 170 °F, [2005 350Z](https://charm.li/Nissan-Datsun/2005/350Z%20V6-3.5L%20%28VQ35%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 76 °C, [2001 Frontier 3.3](https://charm.li/Nissan-Datsun/2001/Frontier%20SC%20Crew%20Cab%202WD%20V6-3.3L%20SC%20%28VG33ER%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 82 °C |
| Toyota, Lexus, Scion | 80 °C | [2005 Celica](https://charm.li/Toyota/2005/Celica%20L4-1.8L%20%281ZZ-FE%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 80 °C |
| Jaguar | 80 to 82 °C | [1999 XJR](https://charm.li/Jaguar/1999/XJR%20%28X308%29%20V8-4.0L%20SC%20%28AJ26%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 80 °C, [2003 X-Type](https://charm.li/Jaguar/2003/X-Type%20%28X400%29%20V6-2.5L/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 82 °C |
| Mazda | 80 to 84 °C | [2006 MX-5](https://charm.li/Mazda/2006/MX-5%20Miata%20L4-2.0L/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 80 °C, [1999 MX-5](https://charm.li/Mazda/1999/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 83.5 °C |
| Mitsubishi | 80 to 88 °C | [2005 Lancer Evolution](https://charm.li/Mitsubishi/2005/Lancer%20Evolution%20L4-2.0L%20DOHC%20Turbo/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 80 °C, [2005 Outlander](https://charm.li/Mitsubishi/2005/Outlander%20L4-2.4L%20SOHC/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 82 °C, [2005 Endeavor](https://charm.li/Mitsubishi/2005/Endeavor%20V6-3.8L%20SOHC/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 88 °C |
| Suzuki | 80 to 88 °C | [2006 Grand Vitara](https://charm.li/Suzuki/2006/Grand%20Vitara%202WD%20V6-2.7L/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 80 °C, [1999 Swift](https://charm.li/Suzuki/1999/Swift%20L4-1298cc%201.3L%20SOHC%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 88 °C |
| Geo | 80 to 88 °C | [1996 Tracker](https://charm.li/Geo/1996/Tracker%204x2%20L4-1.6L%20VIN%206/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 180 °F |
| Kia | 80 to 88 °C | [2003 Optima V6](https://charm.li/Kia/2003/Optima%20V6-2.7L/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 80 °C, [2003 Rio](https://charm.li/Kia/2003/Rio%20Cinco%20L4-1.6L%20DOHC%2016V/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 86.5 °C |
| Ford, Lincoln, Mercury | 80 to 90 °C | [2006 Mustang V8](https://charm.li/Ford/2006/Mustang%20V8-4.6L%20VIN%20H/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 80 °C, [2006 F-150 5.4](https://charm.li/Ford/2006/F%20150%202WD%20Pickup%20V8-5.4L%20VIN%205/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 87 °C, [2006 Escape 2.3](https://charm.li/Ford/2006/Escape%202WD%20L4-2.3L%20VIN%20Z/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 90 °C |
| Chrysler, Dodge, Jeep, Plymouth, Ram | 80 to 90 °C | [2007 Liberty](https://charm.li/Jeep/2007/Liberty%202WD%20V6-3.7L%20VIN%20K/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 80 °C, [1999 Cherokee](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 195 °F |
| GM makes | 82 to 91 °C | [2004 Sunfire](https://charm.li/Pontiac/2004/Sunfire%20L4-2.2L%20VIN%20F/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 82 °C, [2005 Savana 5.3](https://charm.li/GMC/2005/Savana%201500%20RWD%20V8-5.3L%20VIN%20T/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 87 °C, [2005 L-Series V6](https://charm.li/Saturn/2005/L%20Series%20V6-3.0L%20VIN%20R/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 91 °C |
| Volkswagen, Audi | 85 to 87 °C | [2006 Golf TDI](https://charm.li/Volkswagen/2006/Golf%20%281J1%29%20L4-1.9L%20DSL%20Turbo%20%28BEW%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 85 °C, [2006 Rabbit](https://charm.li/Volkswagen/2006/Rabbit%20%281K1%29%20L5-2.5L%20%28BGP%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 87 °C |
| Mercedes-Benz | 87 °C | [2003 ML 320](https://charm.li/Mercedes%20Benz/2003/ML%20320%20%28163.154%29%20V6-3.2L%20%28112.942%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 87 °C |
| BMW, MINI | 89 to 95 °C | [2004 Cooper](https://charm.li/Mini/2004/Cooper%20%28R50%29%20L4-1.6L%20%28W10%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 89 °C, [1998 328i](https://charm.li/BMW/1998/328i%20%28E36%29%20L6-2793cc%202.8L%20DOHC%20%28M52%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 92 °C, [1998 318i](https://charm.li/BMW/1998/318i%20%28E36%29%20L4-1895cc%201.9L%20DOHC%20%28M44%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Thermostat/Specifications/) 95 °C |
| Any other make | 80 to 90 °C | Advance Auto Parts, above: 180 to 195 °F |

The test calls the coolant normal from the upper number, and stuck open when it stays more than 11 °C (20 °F) under the lower one. Between the two it is borderline, and Otto asks for the opening temperature of the car's own thermostat. The 11 °C come from [California's rule](https://www.law.cornell.edu/regulations/california/13-CCR-1968.2), which counts a thermostat as failed when the coolant does not come within 20 °F of the thermostat's rated temperature.

- Three cars open below their make's range, and a healthy one still stays clear of the stuck-open line: the 1998 Corolla at 74 °C, the Saturn VUE V6 at 76 °C, and the 2006 Touareg at 80 °C.
- The BMW M5 (E39) and Z8 open at 79 °C, one degree over BMW's stuck-open line, so the test can wrongly call a healthy one stuck open.
- Geo's range rests on the Tracker, and on Suzuki and Toyota, which built the other Geo cars.
- No thermostat page was found for the 2011 to 2016 F-150 with the 3.5 EcoBoost, so it gets Ford's range.
- The freeze frame screen's normal band for coolant is 80 to 105 °C. It starts at 76 °C for Honda, Nissan, and Subaru, and ends at 112 °C for BMW.

Stall temperature of a stuck-open thermostat: no fetched source gives a number. Samarins says temperature drops below normal while driving, especially on the highway in cold weather, and that near 194 F in cold weather the thermostat closes again. Advance says the engine never reaches optimal temperature. Do not state a specific stall figure to users. The RP target of 160 to 170 F implies a stuck-open engine sits below that when the code sets (inference).

ECT versus IAT on a cold start:

- RP: at cold start ECT and IAT should read nearly the same. After warm-up IAT is usually about 100 F below ECT.
- 7zap: with the engine cold, ECT should be within about 3 to 5 C of ambient or IAT. Larger offset suggests a biased sensor. Its example treats 0 C ECT versus 12 C ambient as a fault.
- Rick's Free Auto Repair (GM example): EVAP enable needs IAT versus ECT within 10.8 F (6 C).
- IDX gives no tolerance. The ford-trucks forum thread saw 2.8 F difference after a cold soak and called it acceptable (anecdote).

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| Thermostat replacement | 616 to 716 (labor 195 to 286, parts 421 to 429) | RPE, IDX |
| Thermostat replacement | 470 to 505 | JERRY |
| Thermostat replacement | 150 to 370 | Samarins |
| Overall P0128 repair | 150 to 500 | AN |
| ECT sensor | 200 to 400 (AN), 499 to 585 (IDX) | AN, IDX |
| Diagnosis | 75 to 150 | JERRY |
| Coolant leak diagnosis | 60 to 88 | IDX |
| Coolant change | 440 to 512 | IDX |
| Fan relay | 98 to 116 | IDX |

Settled range: 150 to 720 for a thermostat job, with 300 to 700 as the typical shop quote. ECT sensor 200 to 585.

Sources: https://repairpal.com/OBD-II-Code-P0128, https://www.identifix.com/?p=3248, https://www.yourmechanic.com/article/p0128-obd-ii-trouble-code-coolant-thermostat-coolant-temperature-below-thermostat-regulating-temperature-by-evan-clay, https://www.kbb.com/obd-ii/p0128, https://www.edmunds.com/obd-dtc/p0128-code.html, https://www.oreillyauto.com/how-to-hub/check-engine-light-code-p0128-coolant-temperature-below-thermostat, https://getjerry.com/car-repair/p-zero-one-two-eight-engine-code, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0128, https://repairpal.com/estimator/thermostat-replacement-cost, https://samarins.com/glossary/thermostat.html, https://shop.advanceautoparts.com/r/advice/cars-101/how-a-car-thermostat-works-and-signs-that-it-needs-replacement, https://ebay.com/motors/blog/symptoms-and-fixes-for-a-bad-thermostat, https://engineerfix.com/how-long-does-it-take-for-a-car-engine-to-warm-up/, https://www.minneapolis.aaa.com/magazine/automotive/warming-your-car, https://7zap.com/uk/articles/engine/engine-coolant-temperature-sensor-symptoms-testing-and-replacement/, https://ricksfreeautorepairadvice.com/getting-the-evaporative-emissions-system-monitor-ready/, https://www.ford-trucks.com/forums/1389443-eot-vs-ect-on-cold-soak.html

## J. Mode 06 misfire counters and fuel trims

What sources say:

- Motor magazine (July 2011, Ford): for CAN systems TID $0B is misfire history over the last 10 drive cycles and TID $0C is the current or most recent test. Component IDs $01 to $08 map to cylinders 1 to 8. TID $50 covers misfires not tied to one cylinder and usually sets P0300. Early Fords use $51, later non-CAN Fords use $53. Misfire monitoring is suspended when fuel is below 15 percent.
- Fender Bender (Ford, pre-CAN): TID $50 shows 0 with key on engine off and a live count with the engine running, updating every 1,000 revolutions. TID $53 (or $51 on early OBD2) gives per-cylinder rates, updates only when a higher rate is seen, and usually freezes when a code is pending or set. $54 and $55 hold the highest catalyst-damaging and emissions rates. $56 is a raw count of cylinder events toward completing the monitor, threshold cylinders times 500, and counts with the engine running. Multiply most values by 0.0015 for percent. The monitor can show complete without working.
- Motor (June 2008): misfire counters were absent from Mode 1 and appear in Mode 6. Example showed a Misfire Count of 3640 and a Misfire EWMA of 577. The PCM can stop counting once it has identified the faulty cylinder, so counters may not respond after the light is on. The article defines EWMA as an exponentially weighted moving average.
- Automotive Tech Info (Practical Uses of Mode 06): Ford TIDs $51 (1996 to 98) and $53 (1997 and later). Component IDs above the cylinder count are bogus. Clearing codes erased the misfire data in that example. Most scan tools do not show these counts in the enhanced data stream.
- OBD Auto Doctor: counts below the threshold set no code. Compare cylinders against each other, since a healthy engine is near zero.

Answers to the planned questions:

- Does the current-cycle count update live? Partly. Fender Bender says $50 and $56 move live with the engine running, and $53 updates only on a new high. No source confirms live update of $0C under J1979 CAN. Treat a refresh as needed, not guaranteed live.
- Poor reporters: older Fords with TIDs $50 to $56 as above, and any car where the PCM stops counting after a code sets (Motor 2008).
- OBDMID A1 for all cylinders and A2 to AD per cylinder: no fetched source states this. The GM CAN Mode $06 document needs a login. Treat as unverified.
- Fuel trims: RP says over 10 percent long-term trim on one bank suggests a vacuum leak or intake manifold problem. IDX says strongly positive trims at idle that improve with RPM indicate unmetered air, and lists MAF comparison and fuel pressure tests. 7zap says trims should settle within about 5 to 8 percent after a drive cycle. Lean trims plus random misfire fit the vacuum leak, MAF, or fuel delivery pattern (RP, IDX).

Sources: https://www.motor.com/magazinepdfs/072011_09.pdf, https://www.motor.com/magazine-summary/diagnosing-ford-misfires/, https://www.fenderbender.com/running-a-shop/operations/article/33022601/ford-mode-06-misfire-tests, https://www.motor.com/magazine/pdfs/062008_05.pdf, https://automotivetechinfo.com/wp-content/uploads/2006/11/Practical-Uses-of-Mode-06.pdf, https://www.obdautodoctor.com/tutorials/using-obd2-mode-06-for-advanced-car-diagnostics/, https://repairpal.com/OBD-II-Code-P0300, https://www.identifix.com/blogs/p0300-code-the-guide-to-diagnostics-and-repair/, https://7zap.com/uk/articles/engine/engine-coolant-temperature-sensor-symptoms-testing-and-replacement/

## K. EVAP monitor enable conditions

Vehicle Service Pros, vacuum-test systems (Ford and GM):

- Fuel level 15 to 85 percent with a stable level signal.
- Cold start, when coolant is near ambient, for systems without a tank temperature sensor.
- Ambient 40 to 100 F, some models 86 F upper limit.
- Steady conditions. Most GM small-leak tests run at idle.
- Barometric pressure above 22 inHg (Ford) or 19 inHg (GM).
- No engine fault codes present.

Vehicle Service Pros, pressure-test systems (Chrysler since 1996):

- Cold start, ambient 40 to 86 F.
- Fuel level 30 to 85 percent for the small-leak test, 15 to 85 percent for the large-leak test.
- Speed under 35 mph, run time over 10 seconds, battery 10 to 15 V.

Rick's Free Auto Repair (one GM example, check the manual for others):

- Fuel level 15 to 85 percent, ambient and IAT 39 to 86 F, IAT within 10.8 F of ECT, ignition voltage 11 to 18 V.
- Drive cycle ends with ignition off and the car undisturbed for 45 minutes.
- No cold soak duration is stated.

YM P0455: the tank should be 1/4 to 3/4 full for accurate testing, which sits inside the 15 to 85 window.

What Otto can tell users: the monitor runs after the car sat cold, with tank between about 15 and 85 percent (safest 30 to 75 percent), mild weather (about 40 to 86 F), and no other fault codes. Then a steady drive and a parked, undisturbed car afterward.

Sources: https://www.vehicleservicepros.com/21176700, https://ricksfreeautorepairadvice.com/getting-the-evaporative-emissions-system-monitor-ready/, https://ricksfreeautorepairadvice.com/evaporative-system-evap-monitor-i-m-evap-monitor/, https://www.yourmechanic.com/article/p0455-obd-ii-trouble-code-system-gross-leak-evaporative-emission-by-john-nelson

## O2 sensor codes

Fetched on 2026-12-17. Code families by position: the first digit pair names the bank (P013x, P014x are bank 1, P015x, P016x are bank 2) and the last position names the sensor (1 upstream, 2 downstream, 3 after a second converter). Only pages for P0131, P0133, P0134, P0135, P0137, P0138 and P0141 gave code-specific content. The other codes in each group are treated as the same fault on another bank or sensor position. That is an inference, not a sourced claim. RP pages for P0132, P0135 and P0155 list no causes or costs. The AN P0132 and P0133 pages are indexes with no data.

Group membership: heater circuit P0135, P0141, P0147, P0155, P0161, P0167. Low voltage P0131, P0137, P0143, P0151, P0157, P0163. High voltage P0132, P0138, P0144, P0152, P0158, P0164. Circuit, slow response, no activity: P0130, P0133, P0134, P0136, P0139, P0140, P0142, P0145, P0146, P0150, P0153, P0154, P0156, P0159, P0160, P0162, P0165, P0166.

Shared sensor cost (USD, sensor replacement):

| Source | Figure |
| --- | --- |
| RPE oxygen sensor replacement | 440 to 523 total (labor 93 to 136, parts 347 to 387) |
| JERRY | 159 to 247 typical, up to 600 to 800 for premium or hard-to-reach. Upstream (often wideband) costs about 100 to 250 more than downstream. Labor 0.5 to 0.8 hr easy, 1.5 to 2.0+ hr behind shields. Seized sensor adds 40 to 150. |
| AN P0131 | 200 to 300 with labor |
| AN P0135, P0137, P0141 | 360 to 520 with labor |
| AN P0134 | 120 to 900, contents not stated |
| Rick's (P0133 page) | 150 to 300 typical, up to 695 or more |

## L. Heater circuit: P0135, P0141, P0147, P0155, P0161, P0167

Causes, in the order of the AN P0135 and P0141 pages and Samarins (none ranks by frequency):

1. Failed sensor heater element: high resistance, open, or short (AN, KBB, B&FE).
2. Blown or missing heater fuse, or a bad relay (AN, Samarins, B&FE).
3. Damaged or corroded connector or harness, open power or ground, water in the harness (AN, Samarins, KBB).
4. Contamination by oil or carbon on the sensor (AN, KBB).
5. Low battery charge, wrong aftermarket sensor (Samarins).
6. Exhaust leak making the sensor look inactive, and PCM or software (AN, Auto Success). Rare.

First steps:

- Clear the code and see if it returns (AN, Samarins). Check the heater fuse and relay (Samarins, AN P0141).
- Check for 12 to 14 V at the sensor power wire with ignition on (AN P0141).
- Unplug the sensor and measure heater resistance. If it is open or low, the sensor is probably bad (B&FE).
- Fix wiring faults too. B&FE warns the code can return if only the sensor is replaced.

Numbers, as each source states them:

| Fact | Figure | Source |
| --- | --- | --- |
| Heater resistance, general | 0.9 to 10 ohms, depending on vehicle | Samarins |
| Heater resistance | 10 to 25 ohms, check specs | B&FE |
| Honda example | spec 2.5 to 4 ohms, failed sensor 235 kilohms, new sensor 2.6 ohms | Samarins |
| GM example | 5.5 ohms at 60 F | Auto Success |
| Heater current limits, GM example | over 2.0 or under 0.3 A for 30 s (caption), or over 1.375 or under 0.25 A for 10 s (text) | Auto Success |
| Heater fuse, GM example | 15 A | Auto Success |
| Warm-up | 20 to 60 s with heater | aa1car |
| Healthy sensor feedback | under 2 minutes | KBB |

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| Diagnosis | 50 to 200 | AN P0135 |
| Heater fuse replacement | 195 to 220 | AN P0135 |
| Wiring harness | 190 to 230 (AN P0135), 100 to 1,500 (AN P0141) | AN |
| Sensor | 360 to 520 | AN; see shared table |

Settled range: fuse or wiring 100 to 250, sensor 160 to 520 (downstream at the low end).

Sources: https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0135/, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0141, https://www.samarins.com/diagnose/p0135.html, https://www.brakeandfrontend.com/oxygen-sensor-heater-codes/, https://www.autosuccessonline.com/chasing-oxygen-sensor-heater-codes/, https://www.kbb.com/obd-ii/p0135/, https://repairpal.com/obd-ii-code-p0135-and-p0155

## M. Low voltage, reads lean: P0131, P0137, P0143, P0151, P0157, P0163

Causes, in order:

1. Failed or aged sensor (YM says most commonly age and wear; Rick's P0138 page does the same for the high code).
2. Wiring: damage, open or short, high resistance, loose connector (YM, AN, obdadvisor).
3. A true lean engine: vacuum leak, low fuel pressure, MAF (AN, obdadvisor, O'Reilly).
4. Exhaust leak ahead of the sensor (AN, O'Reilly, YM P0137).
5. Sensor heater circuit fault (YM, obdadvisor).
6. Coolant temperature sensor, misfire, plugged catalyst on the downstream code (AN P0131, P0137).
7. PCM or software (AN, obdadvisor). Rare.

First steps: read freeze frame, clear, and road test (YM, AN, obdadvisor). Inspect wiring and do a wiggle test. Check vacuum hoses. Compare the downstream sensor with the upstream sensor (AN P0137). Check fuel trims and fuel pressure.

Numbers:

- P0137 sets below 0.21 V (210 mV) for over 20 s per AN. YM P0137 says below 0.21 V while that bank is commanded rich.
- YM and AN P0131 say sensor voltage should be "under 1 V".
- AN P0137 says a downstream sensor should read about 0.45 V when the converter is warm.

Cost (USD): AN P0131 sensor 200 to 300, vacuum leak 100 to 200, exhaust weld 100 to 200, fuel regulator 200 to 400, fuel pump 1,300 to 1,700. AN P0137 rear sensor 360 to 520, vacuum leak 12 to 202, exhaust manifold weld 200 to 350, regulator 260 to 870, catalytic converter 450 to 4,200. Diagnosis 75 to 150 (AN), 154.99 to 164.99 (YM, with 50 credit).

Settled range: 100 to 350 for a leak fix, 160 to 520 for a sensor.

Sources: https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0131/, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0137, https://www.yourmechanic.com/article/p0131-obd-ii-trouble-code-oxygen-sensor-fault, https://www.yourmechanic.com/article/p0137-obd-ii-trouble-code-o2-sensor-circuit-low-voltage-bank-1-sensor-2-by-jay-safford, https://obdadvisor.com/codes/code/p0131-code, https://www.oreillyauto.com/how-to-hub/check-engine-light-codes-p0136-p0137-p0138

## N. High voltage, reads rich: P0132, P0138, P0144, P0152, P0158, P0164

Causes, in the page order of Rick's P0138 page, the only page with a list:

1. Faulty rear sensor (described as most common).
2. Short to voltage in the signal circuit (also O'Reilly).
3. A truly rich engine: leaking injector, high fuel pressure, MAF (Rick's, O'Reilly).
4. Exhaust leak near the sensor, less common.
5. Contamination by oil, coolant or fuel (Rick's; NGK lists silicone, lead, coolant, oil, soot).

First steps (Rick's): confirm stuck above 0.9 V in live data and compare with upstream. Force lean with a controlled vacuum leak, and the voltage should drop fast. Inspect wiring for shorts to power. Check fuel trims, where negative trims mean rich. Rick's says 70 to 80 percent of cases are fixed by replacing the downstream sensor after the circuit is confirmed good.

Numbers: Rick's gives normal downstream 0.6 to 0.8 V and a fault at above 0.9 V for too long. NGK says a rich sensor produces 800 to 1000 mV. RP P0132 gives nothing but "moderate" severity.

Cost (USD): no page gives a code-specific figure. Use the shared sensor table, plus the AN P0137 rows for leak, regulator and catalyst repairs.

Sources: https://ricksfreeautorepairadvice.com/common-causes-of-a-p0138-code-o2-sensor-high-voltage/, https://www.oreillyauto.com/how-to-hub/check-engine-light-codes-p0136-p0137-p0138, https://repairpal.com/obd-ii-code-p0132, https://ngksparkplugs.com/wp-content/uploads/2019/04/Oxygen-Sensors.pdf

## O. Circuit, slow response, no activity

Codes: circuit P0130, P0136, P0142, P0150, P0156, P0162. Slow response P0133, P0139, P0145, P0153, P0159, P0165. No activity P0134, P0140, P0146, P0154, P0160, P0166.

Slow response causes (Rick's P0133, the only ranked list):

1. Worn or contaminated sensor: carbon, oil, additives.
2. Exhaust leak upstream of the sensor, which lets in outside air.
3. Wiring damage.
4. Mixture problems: vacuum leak, dirty MAF, fuel delivery.

No activity causes (AN P0134, page order): failed upstream sensor, heater circuit fault (fuse, relay, power, ground), damaged wiring or connector, exhaust leak, vacuum or intake leak, fuel or air metering, PCM (uncommon). O'Reilly's P0136 list: failing downstream sensor, wiring or connectors, exhaust leaks near flanges, heater power or ground, shorts or opens, catalyst or fuel problems. Circuit codes follow the same list as groups M and N.

First steps: confirm the code and check other codes. Watch live data warm. A slow sensor shows a noticeably slow switching rate (Rick's). Inspect wiring and connectors. Check for exhaust leaks ahead of the sensor, then fuel trims, intake leaks and MAF. Replace the sensor last. Rick's says "Even a small leak near the exhaust manifold" skews readings. Auto Success blocked the exhaust with a rag at idle to see if voltages recovered.

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| Diagnosis | 50 to 170 (AN P0134), 140 to 225 at a dealer (Rick's) | AN, Rick's |
| Sensor | 120 to 900 (AN P0134), 150 to 300 typical (Rick's) | AN, Rick's |
| Wiring repair | 225 to 350 | Rick's |
| Intake or vacuum leak | 100 to 1,500+ | AN P0134 |
| Exhaust leak | 300 to 3,000+ (AN P0134), 200 to 4,000 (AN P0141) | AN |
| ECM | 900 to 2,200 | AN P0134 |
| Overall | 295 to 695 | Rick's |

Settled range: sensor 150 to 520, wiring 225 to 350, exhaust leak 100 to 350 for a weld and much more for a pipe or manifold.

Sources: https://ricksfreeautorepairadvice.com/p0133-code-what-it-means-what-causes-it-and-how-to-fix-it/, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0134/, https://www.oreillyauto.com/how-to-hub/check-engine-light-codes-p0136-p0137-p0138, https://www.autosuccessonline.com/chasing-oxygen-sensor-heater-codes/, https://ricksfreeautorepairadvice.com/when-to-replace-an-oxygen-sensor-tests-to-perform/, https://repairpal.com/oxygen-sensor-replacement, https://jerry.ai/car-repair/estimates/oxygen-sensor-replacement/

## P. Narrowband live thresholds

Upstream sensor, as each source states it:

| Fact | Figure | Source |
| --- | --- | --- |
| Normal swing | 0.1 to 0.9 V | obdadvisor, Rick's, Motor Aug 2011 |
| Rich and lean limits | rich up to about 0.9 V, lean about 0.2 V or less | aa1car |
| Rich and lean limits | at least 0.800 V rich, below about 0.200 V lean | Motor Nov 2000 |
| Rich and lean limits | above 0.800 V up to 0.940 V, below 0.200 V; down to 150 mV negative is okay | Motor Jun 2012 |
| Rich and lean outputs | 800 to 1,000 mV rich, 100 to 200 mV lean | NGK |
| Midpoint | about 0.45 V (stoich) | aa1car, obdadvisor |
| Switching at 2,000 to 2,500 rpm | once per second (carbureted), 2 to 3 per second (TBI), 5 to 7 per second (multiport) at 2,500 rpm | aa1car |
| Switching at 2,000 rpm | about once per second (1 Hz) | Motor Jun 2012 |
| Crosscounts | between 1 and 5 per second | Motor Nov 2000 |
| Cycles | at least 7 or 8 rich-lean cycles in 5 s at a steady 2,000 rpm, hot | Motor Aug 2011 |
| Snap test transition | 0.800 to 0.200 V in under 150 ms; under 100 ms to 0.9 V on propane | Motor Jun 2012, aa1car |
| Lean test | sensor drops to 0.1 V | aa1car |
| Idle cycling | roughly once per second | obdadvisor |
| Warm-up | no function below 600 F, up to 3 min unheated | Motor Nov 2000 |

Stuck states (obdadvisor): stuck lean is 0.1 to 0.45 V, stuck rich is 0.45 to 0.9 V, stuck at 0.45 V means inactive (failure, open wire or blown heater fuse). Motor Nov 2000 says a steady mid value likely means the engine is not warm, and a steady low or high that does not respond to propane or a vacuum leak means a bad sensor. Lazy: no source gives a voltage. Motor and aa1car define it by transition time (over about 100 to 150 ms) or too few cycles. A dying Civic sensor in Motor Aug 2011 swung only about 0.20 to 0.70 V, then flatlined near 0.10 V.

Downstream sensor with a working catalyst: the sources disagree.

| Figure | Source |
| --- | --- |
| 0.5 to 0.7 V once warm | obdadvisor |
| 0.6 to 0.8 V | Rick's P0138 |
| about 0.45 V steady | AN P0137 |
| 0.45 V or higher average, little activity | aa1car |
| "most of its time below 500 mV", switch ratio about 0.05 of upstream | Motor May 2010 |
| steady about 250 mV on one Toyota | Motor Jul 2010 |
| Failed catalyst: switches 0.1 to 0.9 V like upstream (obdadvisor), ratio about 0.9 (Motor May 2010) | |

Dead downstream: obdadvisor says totally stuck at 0 V, fixed at 1 V, or no response to a throttle snap. Motor reports a healthy-looking rear sensor at a steady 40 mV on a Silverado at idle (Jul 2010) and 40 mV on another truck (May 2010). So a flat low reading alone does not prove a dead sensor.

Exhaust leak near a sensor: Rick's and O'Reilly say it lets in outside air and skews readings. Auto Success says it can make upstream and downstream sensors look inactive. No source gives voltage numbers for a leak.

Sampling at 1 Hz (inference from the figures above, not stated by any source): Motor Jun 2012 says a scan tool giving about 7 samples per second is "just enough" for transitions. At 1 sample per second against a switch rate of 1 to 7 per second, crosscounts and transition time cannot be measured, and bobistheoilguy posters say a generic scan tool cannot count switches and crosscounts is not a standard OBD-II parameter. Safe checks at 1 Hz over about 20 s of steady 2,000 to 2,500 rpm on a warm engine:

- Spread of 10th to 90th percentile. Healthy upstream should span most of 0.2 to 0.8 V. A spread under about 0.3 V suggests a lazy or stuck sensor.
- Whether any sample crosses 0.45 V. An upstream sensor that never crosses in 20 s is stuck lean (all below) or stuck rich (all above).
- A mean near 0.45 V with tiny spread suggests an inactive sensor.
- Downstream: judge by spread and by whether it tracks upstream. Do not use an absolute mean.

Sources: https://www.aa1car.com/library/o2sensor.htm, https://www.motor.com/magazine/pdfs/112000_05.pdf, https://www.motor.com/wp-content/uploads/Driveability-Corner-June-2012.pdf, https://www.motor.com/magazine/pdfs/082011_04.pdf, https://www.motor.com/magazine/pdfs/052010_02.pdf, https://motor.com/wp-content/uploads/TroubleShooter-July-2010.pdf, https://ngksparkplugs.com/wp-content/uploads/2019/04/Oxygen-Sensors.pdf, https://obdadvisor.com/test-o2-sensor-with-scanner/, https://bobistheoilguy.com/forums/threads/how-to-diagnose-lazy-o2-sensors.209162

## EGR codes

Pages fetched on 2026-12-17. RP EGR pages give no costs. AN code pages for P0402, P0403 and P0405 are indexes with no data, so AN figures come from the P0401 page and are reused for the whole family. YM pages are the Jay Safford articles. MB = `https://mechanicbase.com/trouble-code/p0405/`. No source called any cause the most common except where noted. Diesel: no fetched page covers diesel EGR, which uses the same codes but different valves and coolers, so keep these playbooks gasoline only.

## Q. P0400 and P0401 EGR flow insufficient

Causes, in page order (RP, AN, YM agree on the set):

1. Carbon restriction in the EGR passages or tube (RP lists it first, "usually from carbon buildup"; AN lists a clogged valve first, then carbon in the tube).
2. Defective or clogged EGR valve.
3. Missing vacuum or electrical signal to the valve: EGR vacuum supply solenoid, broken vacuum line, wiring (RP, AN, YM).
4. Bad feedback sensor: MAP, DPFE, EGR position, or EGR temperature (RP, AN). YM says temperature sensors "tend to get a lot of carbon buildup."
5. ECM fault or software update, called rare (AN).

RP says P0401 "is often not a problem with the egr valve itself." No P0400 page was fetched, so P0400 follows P0401.

First steps:

- Save freeze frame data first (RP).
- Check that the valve gets vacuum, and that the control solenoid holds vacuum before replacing the valve (RP, YM). This applies to older vacuum-operated valves.
- Open the valve at idle. The engine should stumble or die. RP says stumbling without dying suggests restriction, and no RPM change suggests a plugged system.
- At 3000 RPM, open the valve fully. RP says manifold vacuum should drop "at least 3" of mercury."
- Check that the front O2 reading drops and short-term fuel trim rises when the valve opens (RP).
- Clean carbon from the EGR tubes to the intake and from the valve, and clean the passages when replacing a valve (YM, AN).
- Ford DPFE hoses: not presented as common by any fetched page for P0401. MB, on P0405, does not mention hoses. Leave this out of the playbook.

Symptoms: usually none beyond the light (RP). Pinging or knock under load (RP, YM, AN). AN adds loss of power, rough idle, stalling, poor fuel economy and a failed emissions test. YM says excess NOx fails emissions.

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| Diagnostic fee | 100 to 400 flat, about one hour (AN); 169.99 Ford and Toyota, 184.99 BMW, 50.00 credit (YM) | AN, YM |
| Vacuum leak repair | 100 to 150 | AN |
| EGR control solenoid | 100 to 150 | AN |
| EGR temperature sensor | 150 to 250 | AN |
| DPFE sensor | 150 to 300 | AN |
| EGR valve | 135 to 520 | AN |
| Labor rate | about 50 to 170 per hour | AN |

Settled range: 100 to 400 diagnosis, 100 to 520 for most repairs. Carbon cleaning has no sourced price.

Sources: https://repairpal.com/OBD-II-Code-P0401, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0401, https://www.yourmechanic.com/article/p0401-obd-ii-trouble-code-exhaust-gas-recirculation-flow-malfunction-by-jay-safford

## R. P0402 excessive flow

Causes, in page order:

1. Valve stuck open or not closing: binding, or carbon between the tip and seat (RP, YM).
2. Excess vacuum or signal to the valve: vacuum solenoid fault, or a blocked diaphragm in the back pressure valve (RP, YM).
3. Bad feedback: MAP, DPFE or EVP sensor (RP).
4. EGR temperature sensor reading too much change, often from a partly blocked catalyst causing back pressure (YM).

RP says the code is "often not a problem with the EGR valve itself."

First steps:

- Save freeze frame, then stream DPFE and EVP data under the conditions that set the code (RP).
- At about 2000 RPM, open the valve fully and let it snap shut. A smoother idle suggests it is not closing (RP).
- Check for vacuum at the valve at idle, when it should have none (RP).
- Disconnect the valve and test drive to see if the symptom stops (RP).
- Clean carbon off the valve seat and the temperature sensor, or replace them (YM).

Symptoms: often none (RP). Sometimes rough idle, dying at stop signs, hesitation, misfires, weak acceleration and poor fuel economy (RP). YM says rough running if the valve is stuck open.

Figures on the RP page: EGR position should read 0 percent at idle. DPFE voltage should rise from about 0.5 to at least 1 to 3 volts when the valve opens. Over 2 volts at idle may not set P0402 but can cause related problems.

Cost: the YM and RP pages give only the diagnostic fee (154.99 Ford and Toyota, 164.99 BMW, 50.00 credit, YM). Use the Q table for parts. A catalyst or back pressure valve repair has no sourced price.

Sources: https://repairpal.com/OBD-II-Code-P0402, https://www.yourmechanic.com/article/p0402-obd-ii-trouble-code-exhaust-gas-recirculation-flow-excessive-detected-by-jay-safford

## S. P0403 and P0404 control circuit and range or performance

Causes for P0403, in page order (RP):

1. Defective EGR vacuum solenoid.
2. Restricted EGR passages from carbon.
3. Defective EGR valve.
4. Missing vacuum or electrical signal to the valve.
5. Bad MAP, DPFE, position or temperature sensor feedback.

First steps are the same as Q: check for vacuum and the solenoid, run the valve open test, and compare the 3 inch vacuum drop at 3000 RPM. For a circuit code, check wiring and connectors first (AN lists faulty wiring and corroded connectors). No P0404 page was fetched, so P0404 follows the P0401 and P0403 pages. Symptoms: usually none, sometimes pinging under load (RP). Costs: use the Q table. Solenoid 100 to 150 (AN).

Sources: https://repairpal.com/OBD-II-Code-P0403, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0401

## T. P0405 to P0409 EGR position or pressure sensor circuits

Causes for P0405 (sensor A circuit low), in page order:

- RP: defective EGR position sensor, its connector or wiring, then a defective DPFE sensor or wiring, then a stuck or carbon-filled valve, then missing vacuum, solenoid, or feedback faults.
- YM: sensor return shorted to ground (inside the sensor or in the wiring), or the 5 volt reference open. YM's comments say an internal open in the sensor is usual.
- MB: faulty position sensor, defective valve, DPFE sensor, wiring, then ECM (rare).

First steps:

- Save freeze frame. Check wiring and connector before replacing the sensor (YM).
- Test the position sensor with a scan tool or meter while the valve moves (RP).
- Test the DPFE sensor with a scan tool (RP).
- RP says low sensor voltage is "usually below the .5 - 1.0 voltage range."
- No fetched page for these codes mentions DPFE hoses. Leave Ford hoses out.

Symptoms: light on, sometimes pinging, often none (RP). YM adds stall or hesitation if the ECM opens the valve too far, and pre-ignition if it disables the valve.

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| EGR valve | 350 to 475 (MB); 135 to 520 (AN) | MB, AN |
| DPFE sensor | 125 to 250 (MB); 150 to 300 (AN) | MB, AN |
| EGR position sensor | 75 to 225 | MB |
| Diagnostic fee | 154.99 Ford and Toyota, 164.99 BMW, 50.00 credit | YM |

No page was fetched for P0406 to P0409. They follow the P0405 pages by circuit type.

Sources: https://repairpal.com/OBD-II-Code-P0405, https://www.yourmechanic.com/article/p0405-obd-ii-trouble-code-exhaust-gas-recirculation-sensor-circuit-a-low-by-jay-safford, https://mechanicbase.com/trouble-code/p0405/

## Live EGR PIDs

A generic mode 01 app can read PID 0x2C, "Commanded EGR" (0 to 100 percent, raw divided by 2.55), and PID 0x2D, "EGR Error" (minus 100 to 99 percent, raw divided by 1.28, minus 100). Whether a given car supports them comes from its PID support bits, and the app cannot command the valve, so it can watch commanded versus error but not run an active flow test. Source: https://www.csselectronics.com/pages/obd2-pid-table-on-board-diagnostics-j1979

## Uncertain

- Stuck-open thermostat stall temperature: no source gives a number. A forum thread title mentioned 140 to 150 F on the highway but the page was not read. Do not publish a figure.
- OBDMID A1 and A2 to AD: no fetched source. J1979 text was not found, and the GM CAN Mode $06 PDF needs a login.
- TID $0B and $0C: one source (Motor 2011, Ford-focused). Live update behavior of $0C is not sourced.
- The 15 to 85 percent fuel window and 40 to 100 F ambient: one article (Vehicle Service Pros) plus one GM example. Chrysler small-leak window differs (30 to 85 percent).
- No fetched source covers P0457 by itself, and P0453 and P0450 have no page of their own.
- Pressure sensor cost 265 to 380: AN only. RP gives no costs on any EVAP code page.
- Thermostat cost conflicts: 150 to 370 (Samarins), 470 to 505 (JERRY), 616 to 716 (RPE, IDX), and AN P0128 overall 150 to 500.
- ECT sensor cost conflicts: 200 to 400 (AN) versus 499 to 585 (IDX).
- Filler neck cost conflicts: 60 to 700 (AN P0455) versus 700 to 2,500 (AN P0446). Gas cap ranges from 10 to 120 across AN pages.
- Canister cost conflicts: 200 to 400, 200 to 500, 400 to 510, 460 to 586.
- AutoNation Mobile Service is the former RepairSmith, and its costs are listed per repair with mixed parts-only and parts-plus-labor labels. The repairsmith.com URLs redirect there.
- Several cause lists are in page order, not ranked by frequency by the publisher.
- O2 codes: only P0131, P0133, P0134, P0135, P0137, P0138 and P0141 have code-specific pages. The rest are inferred by bank and sensor position.
- O2 heater resistance: Samarins 0.9 to 10 ohms and B&FE 10 to 25 ohms conflict. Both say to check the service manual.
- O2 heater current limits: Auto Success gives two versions (2.0 and 0.3 A, or 1.375 and 0.25 A). Both are one GM example.
- Healthy downstream voltage: 0.45, 0.5 to 0.7, 0.6 to 0.8, and "mostly below 0.5" all appear. Do not use one number as a pass line.
- Crosscounts: Motor Nov 2000 says 1 to 5 per second, aa1car says 1 to 7 per second by system type. No source states a count per 10 s. The 7 to 8 cycles in 5 s (Motor Aug 2011) rests on one article.
- Lazy sensor voltage: no source gives one. The 1 Hz percentile spread thresholds are my inference, not sourced, and need testing against simulator or road logs.
- Exhaust leak effect on voltage: no source gives numbers.
- O2 costs: sensor ranges conflict, 159 to 247 (JERRY), 200 to 300 (AN P0131), 360 to 520 (AN P0135, P0137, P0141), 440 to 523 (RPE). Upstream versus downstream difference of 100 to 250 is JERRY only. The RP code pages carry no costs.
- AN P0132 and P0133 pages are indexes with no data. The YM P0135 fetch returned an index.
- EGR costs: AN gives one set of figures from the P0401 page, and its P0402, P0403 and P0405 pages had no data. EGR valve is 135 to 520 (AN) versus 350 to 475 (MB). RP gives no costs on any EGR page. Carbon cleaning has no sourced price.
- EGR causes are in page order, not ranked. No fetched source calls Ford DPFE hoses a common cause. No page was fetched for P0400, P0404, or P0406 to P0409, and no diesel page was fetched.
- PIDs 0x2C and 0x2D: one source (CSS Electronics). Real-car support was not checked, and many cars do not report them.
- Wideband catalyst cutoffs (PR 412): a front lambda swing of at least 0.02, a rear swing under 0.2 V for storing, and 0.5 V or more for worn. No source gives these numbers, and no real car has run them yet. Treat them as unvalidated until a drive on Kevin's F-150 3.5 EcoBoost.

## Engine sensor codes

Fetched on 2026-12-18. These codes cover the mass air flow (MAF) sensor, P0100 to P0104, the manifold absolute pressure (MAP) sensor, P0105 to P0109, the intake air temperature (IAT) sensor, P0110 to P0114, the engine coolant temperature (ECT) sensor, P0115 to P0119, the throttle position sensor (TPS), P0120 to P0124, and P0125, insufficient coolant temperature for closed loop. Within each sensor, the circuit, low, high and intermittent codes share one playbook, and the range or performance code has its own. Pages for P0101, P0102, P0106, P0107, P0111, P0113, P0116, P0117, P0118, P0121, P0122 and P0125 gave code-specific content. The other circuit codes are treated as the same wiring fault. That is an inference, not a sourced claim.

More short names:

- TOY = Toyota repair manual pages, as posted on priuschat.com and lc100e.github.io
- KBB = Kelley Blue Book code page, `https://www.kbb.com/obd-ii/<code>`

### U. What a scan tool shows when a sensor circuit fails

| Sensor | Open circuit | Shorted circuit | Source |
| --- | --- | --- | --- |
| ECT | -40 °C (-40 °F) | 140 °C (284 °F) or more | TOY 2010 Prius P0115, P0117, P0118 |
| ECT | -40 when the sensor is unplugged | not stated | Samarins |
| ECT | not stated | above 286 °F (141 °C) with the connector pins jumpered | KBB P0118 |
| IAT | -40 °C (-40 °F) | 140 °C (284 °F) or more | TOY 2UZ-FE P0110, P0112, P0113, and TOY Prius P0113 |
| MAF | about 0.0 g/s, for an open power or signal circuit | 271.0 g/s or more, for an open sensor ground | TOY 3rd generation Prius P0102 |
| TPS | 0 % with 0 to 0.2 V, for an open supply or a short to ground | 100 % with 4.5 to 5.0 V, for an open ground | TOY 2UZ-FE P0120 to P2135 |
| TPS, broken signal wire | 0 % on a Toyota | above 4.5 V on a 2010 Wrangler, with the connector unplugged | [Toyota P0120/41](https://lc100e.github.io/pdf/rm/rm630e/m_di_0045.pdf), [Chrysler P0122](https://s3.amazonaws.com/jeepwranglerjk2010/7c0333dd.html) |

Set points in the same manuals: ECT below 0.14 V or above 4.91 V, IAT below 0.18 V or above 4.91 V, MAF below 0.2 V or above 4.9 V for 3 s, and TPS at 0.2 V or less, or at 4.8 V or more. The Prius TPS page uses 4.535 V for the high code. Healthy TPS readings at closed throttle are 10 to 24 % (2UZ-FE) and 8 to 20 % (Prius), and 64 to 98 % with the pedal down. The Chrysler P0118 page sets the code above 4.93 V and gives no scan tool reading.

Fail-safe values: the Toyota ECM uses 80 °C for the coolant and 20 °C for the intake air while the code is active. The manuals say the tester still shows -40 or 140 for those faults. KBB P0122 says many cars hold the throttle at 6 degrees or less in fail-safe, and that behavior varies by maker.

### V. P0100 to P0104 mass air flow sensor

Causes for the circuit codes, in the order of the Toyota trouble areas: an open or short in the MAF circuit, the MAF sensor, and the ECM. AN P0102 lists the air filter, the MAF, the MAP sensor, vacuum leaks, the catalyst and the ECM, which reads as a list for P0101 rather than for a circuit fault.

Causes for P0101, ranked:

1. A dirty or contaminated sensor (AN first, RP says an under-reporting sensor "can be a common cause", aa1car on dirt and oil from reusable filters).
2. An air leak after the sensor: a split intake boot, a PCV hose, intake gaskets or vacuum leaks (RP first, YM, KBB).
3. A clogged air filter (AN).
4. The sensor or its wiring (RP, AN, KBB).
5. PCM software (RP, AN). Rare.

YM calls a reading outside the normal range the most common cause, and warns against buying a sensor before cleaning it with MAF cleaner. aa1car says to use only electronics or MAF cleaner and not to touch the element.

Airflow at idle:

| Claim | Source |
| --- | --- |
| Idle airflow matches the engine displacement in litres, plus or minus 20 % | Motor, August 2010 |
| Idle g/s roughly equals litres: 2 for a 2.0 L, 3 for a 3.0 L, 5 for a 5.0 L. GM hot-film sensors read 3 to 5 at idle | aa1car |
| Idle reads about 3 to 5 g/s, wide-open throttle about 150 to 200, depending on the engine | RP P0101 |
| The litres rule was 27 % off on average across nine vehicles, and trusting it leads to needless sensor swaps | Gears, May 2023 |

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| MAF sensor replacement | 274 to 381 (labor 51 to 75, parts 223 to 306) | RPE |
| MAF sensor replacement | 250 to 470 | AN P0101, P0102 |
| MAF sensor cleaning | about 180 | AN P0101 |
| Air filter | 55 to 215 | AN P0101 |
| Vacuum leak repair | 10 to 2,000 | AN P0101 |
| Diagnosis | 154.99 to 164.99, with a 50 credit | YM P0101 |

Settled range: 100 to 470 for a circuit code, and 55 to 470 for P0101, for a filter, a cleaning or a sensor.

### W. P0105 to P0109 manifold absolute pressure sensor

Causes: RP P0107 lists the sensor, then its wiring and connections, and warns that a short to ground or an open 5-volt supply gets misread as a bad sensor. AN P0106 lists the sensor or circuit, a vacuum or intake leak, a clogged sensor port or hose, engine mechanical problems, and the ECM. RP says MAP voltage runs from about 4 V or more under acceleration to 1 V or less on deceleration, and drops from about 5 V to under 1 V under 18 to 20 inHg of hand-pump vacuum.

Cost (USD): MAP sensor 201 to 242 (RPE, labor 57 to 83, parts 144 to 158), 130 to 300 (AN P0101, P0106). Vacuum leak repair 100 to 1,000 (AN P0106). ECM 900 to 2,200 (AN P0106).

Settled range: 100 to 300 for a circuit code, and 100 to 1,000 for P0106. The app does not read the MAP value, PID 0x0B, so these codes have no live test.

### X. P0110 to P0114 intake air temperature sensor

Causes for the circuit codes: YM P0113 says the most common causes are damaged or shorted harnesses and sensors shorted inside. AN P0113 lists, in page order, a dirty air filter, the IAT sensor, its connector, an open signal or ground circuit, a shorted signal circuit, wiring near high-voltage leads, the MAF sensor, and the PCM. aa1car says temperature sensor faults come more often from wiring and connectors than from the sensor.

Causes for P0111, in RP order: the IAT sensor, a dirty air filter, the MAF sensor, and the wiring or connections. RP says IAT and ECT should move together.

Cost (USD): IAT sensor 119 to 142 (RPE, labor 49 to 72, parts 70 to 71), 85 to 100 (AN P0113). MAF sensor, when the IAT sensor sits inside it, 235 to 350 (AN P0113). Settled range: 85 to 380.

### Y. P0115 to P0119 engine coolant temperature sensor

Causes for the circuit codes: the Chrysler P0118 page lists a signal or ground circuit shorted to voltage or open, the sensor, and the ECM. AN P0118 lists rusty coolant, low coolant, air pockets, wiring, the connector, the ECM connector, the sensor, the thermostat, an open or short in the signal circuit, and the PCM. RP P0117 warns that the sensor is often replaced when the cause is rusty coolant, a poor connection, chafed wiring or a cooling system fault. Samarins cites bulletins where a vacuum hose or the transmission chafed the sensor harness.

Causes for P0116, in RP order: the sensor, rusty or corroded coolant, and the wiring or connections.

Cold-start comparison, ECT against IAT after the car sits:

| Figure | Source |
| --- | --- |
| Within a degree or two | aa1car |
| Nearly the same at a cold start, and IAT about 100 °F below ECT once warm | RP P0125 (also cited in section I) |
| Within about 3 to 5 °C of ambient or IAT | 7zap (section I) |
| 32 °F IAT against 30.2 °F ECT after a night parked | Samarins |

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| ECT sensor replacement | 499 to 585 (labor 156 to 229, parts 343 to 356) | RPE |
| ECT sensor replacement | 400 to 500 | AN P0101, P0118 |
| ECT sensor labor | 59 to 129 for an average car | Samarins |
| Connector and wiring | 100 to 350 | AN P0118 |
| Coolant flush | 140 to 250 | AN P0118 |

Settled range: 100 to 585.

### Z. P0120 to P0124 throttle position sensor

Causes for the circuit codes: KBB P0122 calls a faulty or broken TPS one of the most common causes and incorrect mounting another, then lists wiring, a short to ground, the pedal position sensor, and a floor mat blocking the pedal. AN P0122 gives the same list and adds the ECM as rare.

Causes for P0121, in RP order: the sensor, a dirty or carbon-filled throttle bore, a floor mat, and the wiring or connections. RP says the TPS signal should rise and fall with rpm and load, and to look for flat spots while the throttle moves.

Cost (USD): TPS replacement 185 to 258 (RPE, labor 78 to 114, parts 107 to 145), 150 to 710 (AN P0101, P0122). Throttle body replacement 623 to 766 (RPE). Throttle body cleaning 170 to 300 (AN P0122). Pedal position sensor 60 to 870 (AN P0122). Settled range: 150 to 770.

### AA. P0125 insufficient coolant temperature for closed loop

Causes, in RP order: the thermostat, the ECT sensor, the IAT sensor, the cooling system, low coolant, dirty coolant, and a cooling fan stuck on. YM lists a disconnected ECT plug first, then connector corrosion, wiring, the sensor, low coolant, the thermostat, and the ECM, and warns against replacing the thermostat before confirming it.

RP procedure: after a stone-cold start, meaning 8 hours off, closed loop needs about 160 to 170 °F within 15 minutes. If the coolant does not get there, RP calls the thermostat the most likely culprit. Below about -10 °F, the coolant must rise at least 70 °F from its start. The `Thermostat` test draws its stuck-open line 11 °C under the temperature where the make's thermostats start to open, 65 to 78 °C, so P0125 reuses that test.

Cost: no fetched P0125 page gives a cost. The AN P0125 page is an index. The playbook uses the P0128 thermostat range from section I, 150 to 750, which also covers an ECT sensor.

### AB. Live thresholds for `SensorReadingCheck`

| Threshold | Value | Basis |
| --- | --- | --- |
| ECT and IAT open circuit | every reading at or below -40 °C | Sourced, TOY and Samarins. -40 °C is also the lowest value PID 0x05 and 0x0F can carry. |
| ECT and IAT short | every reading at or above 140 °C | Sourced for Toyota. Applying it to other makes is inferred. |
| MAF open | every idle reading at or below 0.5 g/s | Inferred. TOY shows about 0.0 g/s, and the litres rule puts the smallest engines near 1 g/s at idle. |
| MAF short | every idle reading at or above 100 g/s | Inferred. TOY shows 271 g/s or more, and RP and aa1car put idle at 2 to 5 g/s. |
| TPS low | every reading at or below 4 % | Inferred from the TOY 0.2 V set point on a 5 V supply. |
| TPS high | every reading at or above 96 % | Inferred from the TOY 4.8 V set point on a 5 V supply. |
| TPS not rising | less than 1 point from idle to a 2,000 to 3,000 rpm parked hold | Inferred. RP says the signal should rise with rpm. No source gives a figure for a parked rev. |
| Idle | 10 s, parked, below 1,500 rpm | Inferred, so that a cold fast idle counts. |

The check gives no verdict on P0101 plausibility. The litres rule for MAF airflow at idle is published (Motor, aa1car), but Gears measured it 27 % off on average and warns that it leads to needless sensor swaps. The rule also needs the engine size, which the live tests do not take.

Sources: https://attachments.priuschat.com/attachment-files/2022/09/227631_2010_Toyota_Prius_Repair_Manual_-_P0115_P0117_P0118.pdf, https://attachments.priuschat.com/attachment-files/2020/10/195529_P0113.pdf, https://lc100e.github.io/pdf/rm/rm1113e/m_di_0050.pdf, https://attachments.priuschat.com/attachment-files/2024/12/261262_3rd_gen_-_P0102.pdf, https://lc100e.github.io/pdf/rm/rm1113e/m_di_0063.pdf, https://attachments.priuschat.com/attachment-files/2023/04/236040_2006_Prius_RM_-_DTC_P0120_P0122_P0123_P0220_P0222_P0223_P2135_Inspect_Proc.pdf, https://s3.amazonaws.com/jeepwranglerjk2010/7c038ddd.html, https://www.samarins.com/glossary/coolant-temperature-sensor.html, https://www.aa1car.com/library/coolant_sensors.htm, https://www.aa1car.com/library/maf_sensors.htm, https://www.motor.com/magazine-summary/driveability-corner-august-2010/, https://gearsmagazine.com/magazine/mass-air-flow-misconceptions/, https://repairpal.com/OBD-II-Code-P0101, https://repairpal.com/OBD-II-Code-P0107, https://repairpal.com/OBD-II-Code-P0111, https://repairpal.com/OBD-II-Code-P0116, https://repairpal.com/OBD-II-Code-P0117, https://repairpal.com/OBD-II-Code-P0121, https://repairpal.com/OBD-II-Code-P0125, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0101, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0102, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0106, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0113, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0118, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0122, https://yourmechanic.com/article/-p0101-obd-ii-trouble-code-mass-airflow-maf-circuit-operating-range-or-performance-problem-by-john-nelson, https://www.yourmechanic.com/article/diagnostic-trouble-code-dtc-p0113-by-jay-safford, https://www.yourmechanic.com/article/-p0125-obd-ii-trouble-code-insufficient-coolant-temperature-for-closed-loop-fuel-control-by-paul-lancette, https://www.kbb.com/obd-ii/p0101, https://www.kbb.com/obd-ii/p0118, https://www.kbb.com/obd-ii/p0122/, https://repairpal.com/estimator/mass-airflow-sensor-replacement-cost, https://repairpal.com/estimator/map-sensor-replacement-cost, https://repairpal.com/estimator/intake-air-temperature-iat-sensor-replacement-cost, https://repairpal.com/estimator/engine-coolant-temperature-sensor-replacement-cost, https://repairpal.com/estimator/throttle-position-sensor-replacement-cost, https://www.repairpal.com/estimator/throttle-body-replacement-cost

### Uncertain for engine sensor codes

- The 140 °C short reading and the MAF and TPS rail readings come from Toyota manuals only. Other makers may clip a shorted sensor at another value. YM P0113 mentions a reading of 240 °F (116 °C) in a passage that mixes up open and short, so a shorted sensor on some cars may sit below 140 °C and read as in range.
- Some ECMs may report a fail-safe value on the live PID instead of the raw reading while a code is active. Toyota substitutes 80 °C and 20 °C inside the ECM but shows -40 or 140 on its tester. No source covers what a generic OBD reader gets on other makes. The in-range verdict says so.
- The MAF rails of 0.5 and 100 g/s, the TPS rails of 4 and 96 %, the 1-point rise, and the 1,500 rpm idle ceiling are inferred.
- On some cars "throttle position sensor A" in P0120 to P0124 may mean a pedal position sensor. The check reads PID 0x11, the throttle position.
- P0100, P0104, P0105, P0108, P0109, P0110, P0112, P0114, P0115, P0119, P0120, P0123 and P0124 have no page of their own here. Their causes are inferred from the sibling circuit codes and the Toyota trouble areas.
- Cause lists on AN pages mix circuit and performance causes, such as an air filter for P0113. The circuit playbooks follow the Toyota trouble areas and aa1car instead.
- Cost conflicts: ECT sensor 400 to 500 (AN) against 499 to 585 (RPE). TPS 185 to 258 (RPE) against 150 to 710 (AN). The TPS range rises to a throttle body, 623 to 766, on cars where the sensor is part of it, which is an inference from the Toyota pages and KBB.
- No fetched page gives a P0125 cost.

## Cam timing and position sensor codes

Fetched on 2026-12-18. These codes cover the variable valve timing system on bank 1, P0010 to P0017, the crankshaft position sensor, P0335 to P0339, and the camshaft position sensor, P0340 to P0344. YM P0011 calls the "A" camshaft the intake camshaft. The bank 2 codes, P0018 to P0025, are not covered yet. No make-specific variants are included. Cause order follows the sources' page order, with "most common" only where a page says so.

More short names:

- OR = O'Reilly Auto Parts how-to page, `https://www.oreillyauto.com/how-to-hub/check-engine-light-codes-p0011-p0014`
- SAM = Samarins code page, `https://www.samarins.com/diagnose/<code>.html`
- MB = MechanicBase code page, `https://mechanicbase.com/trouble-code/<code>/`

### AC. P0010 and P0013 camshaft actuator circuit

Causes, ranked:

1. A failed VVT solenoid, also called the oil control valve. KBB P0010 calls it "the most common cause". AN P0010 lists it first.
2. Wiring and connectors at the solenoid (AN, KBB).
3. Oil sludge or contaminated oil that blocks the solenoid's screen (AN, KBB, YM P0010). YM says sludge "is very common for this fault code". KBB says low oil can stop oil from reaching the actuator.
4. The ECM, which AN calls rare for its software.

AN and YM also list timing chain or belt problems and crank or cam sensor faults. The playbook leaves them out of the circuit code, because a circuit code reports an electrical fault in the solenoid's circuit. YM's P0010 page describes the code as a mechanical timing mismatch, which reads as P0016, so the playbook follows AN and KBB.

First steps: inspect the solenoid's wiring and connector, check for sludge, then measure the solenoid's resistance against the service manual (AN, KBB). No fetched page gives a resistance figure.

Cost (USD), from AN P0010, parts and labor: wiring 100 to 500, VVT solenoid 370 to 440, timing chain or belt 400 to 2,700, ECM and software 1,000 to 2,400. Settled range: 100 to 500, for wiring or a solenoid.

### AD. P0011, P0012, P0014 and P0015 cam timing over-advanced or over-retarded

These four codes share one playbook. P0011 and P0012 are the "A" camshaft, and P0014 and P0015 the "B" camshaft. The fetched pages give the same causes for each.

Causes, ranked:

1. A VVT solenoid that sticks or has a clogged screen or passages. RP P0014 lists it first. YM P0011 and YM P0012 list it first among the parts.
2. Low or dirty oil, or the wrong viscosity. OR lists "low or dirty engine oil" first and "oil of the wrong viscosity" second. RP P0014 lists low oil second and oil that does not meet the maker's requirements fourth. YM P0011 says oil that is too thick clogs the passages. AN P0011 lists thick, dirty or low oil.
3. A cam phaser that is stuck or worn (RP P0014, YM P0011, YM P0012, AN P0011, and OR for P0014).
4. A stretched timing chain or a weak tensioner (RP P0014, OR, AN P0011).
5. A cam or crank sensor, wiring, or the PCM (AN P0011).

The sources do not rank oil above the solenoid by frequency. Oil is the cheapest check, so the fix starts with it, which OR, YM and AN all say to do.

First steps: check that the oil is full, clean and of the right viscosity, and change it if not (OR, YM, AN). Clear the code and road test. Command the solenoid on and off and watch the cam timing change (YM P0012). Check the timing chain for jumped timing (YM P0012).

Cost (USD), from AN P0011:

| Item | Range |
| --- | --- |
| Oil and filter change | 40 to 200 |
| Wiring repair | 50 to 550 |
| Cam sensor | 185 to 320 |
| VVT solenoid | 370 to 440 |
| Cam phaser | 760 to 880 |
| Timing belt | 400 to 1,100 |
| Timing chain | 1,600 to 1,950 |
| PCM update or replacement | 250 to 2,500 |

Settled range: 30 to 1,950, from an oil change to a timing chain. The low end is AN P0016's 30 to 50 oil change.

### AE. P0016 and P0017 crankshaft and camshaft correlation

P0017 is the "B" camshaft. No page was fetched for P0017, so it follows P0016.

Causes, ranked:

1. A stretched timing chain or belt, or one that jumped teeth. AN P0016 lists both first. RP P0016 lists "the engine is not timing correctly" and "worn timing chain".
2. A VVT solenoid or phaser fault. RP P0016 lists the solenoid first and the actuator fifth. AN lists the phaser and the solenoid's filter.
3. Low, dirty or wrong-grade oil (RP second and fourth, AN).
4. A crank or cam sensor, or its wiring (AN).
5. A reluctor ring that slipped, or a broken tone ring, on the crankshaft or camshaft (AN).

First steps, from AN P0016: inspect the wiring, the sensors and the oil control valve. Confirm that the oil is full, clean and the right viscosity. Read the freeze frame, clear the code and road test. Command the oil control valve and watch the cam sensor report the change. AN lists timing chain noise and a hard start or no start among the symptoms. SAM P0341 names a rattle as a sign of a stretched chain.

Cost (USD), from AN P0016: 30 to 50 for an oil change, and 200 to 1,000 for a timing chain, belt or tensioner. AN P0011 gives 1,600 to 1,950 for a timing chain. Settled range: 30 to 1,950, shared with section AD.

### AF. P0335 to P0339 crankshaft position sensor

The circuit, low, high and intermittent codes, P0335, P0337, P0338 and P0339, share one playbook. P0336, range or performance, has its own. Pages for P0335 and P0336 gave code-specific content. The other circuit codes follow P0335. That is an inference.

Causes for P0335, ranked:

1. The crankshaft position sensor. AN calls it the "most common issue". YM says "the most common cause of P0335 is the crankshaft position sensor."
2. Wiring and the connector (AN, YM).
3. A damaged reluctor ring or signal plate, or a torn harmonic balancer (AN, YM).
4. A broken timing belt or chain (AN, YM).
5. The PCM (AN, YM).

Causes for P0336: YM lists, in page order, a broken or worn reluctor wheel, magnet shavings stuck on the sensor or the wheel, burned or shorted wiring, a shorted harness, a broken or corroded connector, misfires, the crank sensor, the cam sensor, and the ECM. MB lists the crank sensor, the cam sensor, the connector, the reluctor ring, a short, timing out of range, and the ECM. YM says the most common mistake is replacing the crank sensor without checking the rest, and says to check the gap between the sensor and the reluctor wheel. The playbook puts the sensor first, as MB does and as both P0335 pages rank it.

No start: YM P0335 says "some vehicles may not start at all". YM P0336 says the car may not start, and may stall or backfire. AN P0335 lists difficulty starting and stalling. RP P0335 rates the code urgent. YM P0335 says a car with drivability problems "should not be driven until it is repaired."

First steps, from AN P0335: crank the engine and check for an rpm signal, which "should typically be between 100 and 500 RPM". Check the connector and wiring, the reluctor ring, the timing belt or chain, and the harmonic balancer. A Hall-effect sensor should read 5 to 13 V, and a variable reluctance sensor about 200 to 2,000 ohms.

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| Crank sensor replacement | 230 to 335 (labor 144 to 211, parts 86 to 124) | RPE |
| Crank sensor replacement | 200 to 400 | AN P0335 |
| Crank sensor replacement | 175 to 350 | MB P0336 |
| Wiring repair | 100 to 1,500 | AN P0335 |
| Harmonic balancer | 420 to 470 | AN P0335 |
| Timing belt | 400 to 1,100 | AN P0335 |
| Reluctor ring | 1,800 to 2,800 (AN), 750 to 2,500 (MB) | AN P0335, MB P0336 |
| ECM | 700 to 2,000 | AN P0335 |

Settled range: 100 to 400, for wiring or a sensor. A reluctor ring, a timing belt or the ECM costs more and sits outside the range.

### AG. P0340 to P0344 camshaft position sensor

The circuit, low, high and intermittent codes, P0340, P0342, P0343 and P0344, share one playbook. P0341, range or performance, has its own. The low, high and intermittent codes follow P0340. That is an inference.

Causes for P0340, ranked:

1. The cam sensor. KBB says "the most common cause is a failing or a defective camshaft position sensor." AN lists it first under "the most common causes".
2. Wiring and the connector (AN, YM, KBB). YM lists them first and calls skipping the wiring check "the most common mistake".
3. The crank sensor (AN, YM).
4. Timing belt or chain problems (KBB, and AN's step to inspect the belt and tensioner).
5. The PCM (AN, YM, KBB).

AN also lists the crank reluctor wheel and incompatible aftermarket sensors.

Causes for P0341, in AN page order: wiring, the sensor, the reluctor wheel, a stretched chain or belt or a worn tensioner, ignition interference, VVT faults, a vacuum leak, and the ECM, called rare. SAM lists the sensor, a badly fitted sensor, the reluctor wheel, debris between the sensor and the wheel, wiring, timing that jumped a tooth or a stretched chain or belt, the VVT system, and ignition interference. AN says long cranking on a low battery can set P0341. The playbook puts the sensor first, as SAM and the P0340 pages do, and leaves out the vacuum leak, which only AN names.

No start: KBB P0340 lists hard starts or not starting at all, and stalling. AN P0340 lists cranking without starting. YM P0340 says the vehicle may not start and calls the code serious. AN P0341 lists hard starts or no start.

Cost (USD):

| Item | Range | Source |
| --- | --- | --- |
| Cam sensor replacement | 224 to 326 (labor 107 to 157, parts 117 to 169) | RPE |
| Cam sensor replacement | 185 to 320 | AN P0340, P0341 |
| Cam sensor replacement | 200 to 450 | MB P0336 |
| Belt tensioner | 250 to 300 | AN P0341 |
| Timing belt | 400 to 1,100 | AN P0340 |
| Timing chain | 1,600 to 1,950 | AN P0341 |
| ECM | 900 to 2,200 (AN P0340), 800 to 1,500 (AN P0341) | AN |

Settled range: 100 to 450, for wiring or a sensor. The 100 low end is the wiring repair figure from AN P0010 and AN P0335.

### AH. Why these codes have no live test

Generic service 01 has no PID for cam timing, cam phaser angle, or the crank or cam sensor signal. The CSS Electronics PID table lists none. PID 0x0E is spark timing advance, not cam timing. Without a cam timing value, no live test can give a verdict on P0010 to P0017.

The crank sensor feeds engine speed, PID 0x0C. A running engine with a steady rpm reading does not clear an intermittent fault. AN P0335 gives a cranking check of 100 to 500 rpm. The app does not use it for these reasons:

- A car that cranks but does not start may report 0 rpm for reasons other than the sensor, and the app cannot tell those apart.
- Every `LiveTest` needs a coolant reading and a running engine held in an rpm band.
- The app samples each value about once a second, which is too slow for a few seconds of cranking.

These reasons are inferred, not sourced.

Sources: https://repairpal.com/OBD-II-Code-P0014, https://repairpal.com/OBD-II-Code-P0016, https://repairpal.com/obd-ii-code-p0335, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0010/, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0011/, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0016, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0335, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0340, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0341, https://yourmechanic.com/article/p0010-obd-ii-trouble-code-a-camshaft-position-actuator-circuit-bank-1-by-paul-lancette, https://www.yourmechanic.com/article/p0011-obd-ii-trouble-code-camshaft-position-a-timing-over-advanced-or-system-performance-bank-1-by-jay-safford, https://yourmechanic.com/article/p0012-obd-ii-trouble-code-camshaft-position-a-timing-over-retarded-bank-1-by-jay-safford, https://www.yourmechanic.com/article/p0335-obd-ii-trouble-code-crankshaft-position-sensor-a-circuit-malfunction-by-spencer-clayton, https://www.yourmechanic.com/article/p0336-obd-ii-trouble-code-crankshaft-position-sensor-a-circuit-range-performance-by-jamahl-walker, https://www.yourmechanic.com/article/p0340-obd-ii-trouble-code-camshaft-position-sensor-circuit-malfunction-by-jamahl-walker, https://www.kbb.com/obd-ii/p0010/, https://www.kbb.com/obd-ii/p0340/, https://www.oreillyauto.com/how-to-hub/check-engine-light-codes-p0011-p0014, https://www.samarins.com/diagnose/p0341.html, https://mechanicbase.com/trouble-code/p0336/, https://repairpal.com/estimator/camshaft-position-sensor-replacement-cost, https://repairpal.com/estimator/crankshaft-position-sensor-replacement-cost, https://www.csselectronics.com/pages/obd2-pid-table-on-board-diagnostics-j1979

### Uncertain for cam timing and position sensor codes

- RP pages for P0011, P0335, P0340 and P0341 had no causes or costs. Only RP P0014 and P0016 listed causes.
- No page was fetched for P0013, P0015, P0017, P0337, P0338, P0339, P0342, P0343 or P0344. They follow their sibling codes by circuit type or by camshaft.
- Cause lists are in page order, not ranked by frequency, except where a page says "most common". No source ranks oil by frequency for P0011 or P0016, so oil is listed second and third. The fix still starts with the oil check, because it is the cheapest step.
- The 30 to 1,950 range for P0011 to P0017 is wide, because a timing chain is a listed cause. AN gives two timing chain figures: 200 to 1,000 (P0016, with the belt and tensioner) and 1,600 to 1,950 (P0011, P0335, P0341).
- Cam sensor cost conflicts: 185 to 320 (AN), 224 to 326 (RPE), 200 to 450 (MB). Crank sensor: 175 to 350 (MB), 200 to 400 (AN), 230 to 335 (RPE).
- The VVT solenoid resistance figure is in each maker's service manual. No fetched page gives one.
- The AN P0335 Hall-effect and reluctance figures are general. The playbook does not use them.

## Idle control codes

Fetched on 2026-12-18. These codes cover the idle control system, P0505, idle speed lower than expected, P0506, idle speed higher than expected, P0507, and the idle air control valve circuit low and high, P0508 and P0509. The SAE table also defines P050A to P050F, P0511, P0518 and P0519. They are not covered yet. No make-specific variants are included. Cause order follows the sources' page order, with "most common" only where a page says so.

More short names:

- CHR = the Chrysler P0506 diagnostic page for the 2010 Jeep Wrangler, `https://s3.amazonaws.com/jeepwranglerjk2010/7c038b82.html`
- MEI = Meineke idle speed glossary page, `https://www.meineke.com/dictionary/idle-speed`

### AI. Electronic throttle cars have no separate idle air control valve

RP P0507 says that after model year 2000 more cars used a drive-by-wire system, with the idle air system built into the electronic throttle body. YM P0506 says "Today, most vehicles have electronic throttle control". SAM P0505 says a separate valve sits near the throttle body on older cars, and on electronic throttle cars the engine computer opens or closes the throttle itself to set the idle. KBB P0505 says the valve is "commonly found" on older cars, and lists electronic throttle actuator problems as a cause. Every idle playbook says so in its fix.

### AJ. P0505 idle control system

Causes, ranked:

1. A vacuum leak. KBB P0505 calls engine vacuum issues "very common" for P0505, P0506 and P0507. SAM lists vacuum leaks first.
2. Carbon in the throttle body or the idle air passages (AN P0505, SAM, KBB).
3. A sticking or failed idle air control valve, or the electronic throttle body (AN P0505 lists the valve's motor first, SAM).
4. Wiring or the connector at the valve or the throttle body (AN P0505, SAM, KBB).
5. An idle relearn that is still needed after the battery was disconnected (SAM).
6. The engine computer, which KBB calls "pretty rare".

AN P0505 also lists the MAF sensor, the TPS, a clogged air filter and a leaking PCV valve. SAM also lists low coolant. The playbook leaves them out of the ranked list. AN P0505 says the code sets on unusual voltage in the valve's circuit. SAM says it sets when the engine computer cannot hold its target idle.

First steps: check for other codes, check the idle against the maker's figure, smoke test for vacuum leaks, clean carbon from the throttle plate and the valve's inlet, inspect the wiring (AN P0505). SAM adds that many cars need an idle relearn after the throttle body or the valve is cleaned or replaced, or after the battery is disconnected.

### AK. P0506 idle speed lower than expected

Causes, ranked:

1. Carbon in the throttle body air passages. YM P0506 says the "common causes" are vacuum leaks and dirty throttle body air passages, and says a common mistake is to skip both checks.
2. A vacuum leak or a stuck PCV valve (YM P0506, CHR, KBB).
3. A sticking idle air control valve or the electronic throttle body (YM P0506, CHR).
4. A restricted intake, such as a clogged air filter or a collapsed duct (CHR, KBB, YM P0506).
5. A faulty power steering pressure switch (YM P0506).
6. The engine computer (YM P0506, CHR).

YM P0506 also lists an exhaust blockage and an internal engine problem.

CHR sets P0506 when "engine speed is 100 RPM or more below idle speed for 7 seconds", with coolant above 70 °C (158 °F). The live test's 70 °C warm floor matches.

### AL. P0507 idle speed higher than expected

Causes, ranked:

1. A vacuum leak, including a cracked intake near the throttle body and a damaged EVAP hose. AN P0507 lists these first and second, YM P0507 lists an intake air leak first, RP lists it second, and KBB calls vacuum issues "very common".
2. A sticking idle air control valve, or carbon in the throttle body (RP first and third, AN, YM P0507).
3. A faulty electronic throttle actuator (AN P0507).
4. A coolant temperature sensor fault (RP, AN P0507). The fast-idle mechanism in the playbook's wording is inferred.
5. The charging system or the alternator (RP, AN P0507, YM P0507).
6. A faulty power steering pressure switch (RP, AN P0507, YM P0507).

AN P0507 also lists the TPS, the MAF sensor, a stuck EGR or PCV valve, a restricted exhaust and the engine computer. RP warns that the idle air control motor is sometimes replaced when carbon in the throttle body was the cause.

### AM. P0508 and P0509 idle air control valve circuit low and high

The two codes share one playbook. KBB P0508 covers both.

Causes, ranked:

1. Carbon in the throttle bore. YM P0509 calls it "By far the most common" cause. YM P0508 lists it last but says to clean the bore first, and calls an early valve swap a common mistake.
2. Wiring or the connector at the valve. YM P0508 lists a shorted or open harness first and a bad connection second. KBB and YM P0509 list circuit faults.
3. A failed idle air control valve (KBB first, YM P0508, YM P0509, RP P0508).
4. A vacuum leak (KBB, YM P0509, RP P0508).
5. The engine computer. YM P0508 and YM P0509 call it "extremely rare", and KBB calls it uncommon.

RP P0508 lists a clogged air filter first, then the valve, the engine computer, a vacuum leak and wiring. The playbook follows YM, which gives reasons for its order.

These codes have no live test. Generic service 01 has no PID for the valve's command or its circuit voltage.

### AN. Cost

| Item | Range | Source |
| --- | --- | --- |
| Idle relearn | 80 to 110 | AN P0507 |
| Throttle body cleaning | about 150 (AN P0505), 170 to 300 (AN P0507) | AN |
| Vacuum hose | 12 to 210 | AN P0507 |
| Intake manifold gasket | 330 to 620 | AN P0507 |
| Vacuum leak repair | 100 to 1,500 | AN P0505 |
| PCV valve | 180 to 220 | AN P0505 |
| Idle air control valve | 120 to 500 (AN P0505), 120 to 1,070 (AN P0507), 315 to 626 for six cars (YM estimates) | AN, YM |
| Electronic throttle body | 520 to 710 | AN P0507 |
| Power steering pressure switch | 150 to 300 | AN P0507 |
| Alternator | 200 to 1,200 | AN P0507 |
| ECT sensor | 400 to 500 | AN P0507 |
| Diagnosis | 154.99 to 164.99, with a 50 credit | YM P0506 |

Settled ranges: 80 to 710 for P0505 to P0507, from an idle relearn to an electronic throttle body. A vacuum leak at the intake manifold, an alternator or an engine computer can cost more and sits outside the range. P0508 and P0509 get 100 to 630, from a wiring repair (AN P0010, section AC) or a cleaning to an idle air control valve.

### AO. Live thresholds for `IdleSpeed`

Generic service 01 gives the engine speed, PID 0x0C, but not the engine computer's target idle. The test compares the warm idle with a fixed band, so it judges only an idle that sits outside what any typical car targets.

| Typical warm idle | Source |
| --- | --- |
| 500 to 700 rpm | GM's scan tool lists for [the 2005 Corvette](https://charm.li/Chevrolet/2005/Corvette%20V8-6.0L%20VIN%20U/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Scan%20Tool%20Data%2C%20Normal%20Values%20and%20Definitions/Scan%20Tool%20Data%20List%20-%20Powertrain%20System/) and [the 2006 Silverado 1500 6.0](https://charm.li/Chevrolet/2006/Silverado%201500%202WD%20V8-6.0L%20VIN%20N/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Scan%20Tool%20Data%20List/) |
| 550 to 650 rpm with a manual transmission, 650 to 750 rpm with an automatic | Toyota's list for [the 2007 Yaris](https://charm.li/Toyota/2007/Yaris%20L4-1.5L%20%281NZ-FE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Data%20List/) |
| 600 to 1,000 rpm | MEI |
| 600 to 800 rpm, varies by make and model | AN P0507 |
| 650 to 750 rpm for most cars | SAM P0505 |
| 750 to 1,000 rpm, with the code set below 750 | YM P0506 |
| 900 to 1,100 rpm for US cars, trucks and SUVs | YM, `https://yourmechanic.com/article/how-does-an-engine-idle-high-and-low` |

| Threshold | Value | Basis |
| --- | --- | --- |
| High idle | average above 1,100 rpm | Sourced as the top of the widest typical band (YM). |
| Low idle | average below 500 rpm | Sourced as the bottom of GM's lists. It was 600 rpm until 2026-12-22, from MEI and AN P0507. |
| Lean at idle | total trim above 10 % on either bank | Reused from `FuelTrims`. Sourced in sections A and J. |
| Warm | coolant at 70 °C or more | Sourced. CHR runs its monitor above 70 °C. |
| Idle | 20 s, parked, between 300 and 2,000 rpm | Inferred, so that a high or a low idle still counts. |

Sources: https://repairpal.com/OBD-II-Code-P0507, https://repairpal.com/OBD-II-Code-P0508, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0505/, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0507/, https://yourmechanic.com/article/p0506-obd-ii-trouble-code-idle-control-system-rpm-lower-than-expected-by-jamahl-walker, https://www.yourmechanic.com/article/p0507-obd-ii-trouble-code-idle-control-system-rpm-higher-than-expected-by-spencer-clayton, https://www.yourmechanic.com/article/p0508-obd-ii-trouble-code-idle-air-control-system-circuit-low-by-valerie-johnston, https://www.yourmechanic.com/article/p0509-obd-ii-trouble-code-idle-air-control-system-circuit-high-by-valerie-johnston, https://yourmechanic.com/article/how-does-an-engine-idle-high-and-low, https://www.yourmechanic.com/services/idle-control-valve-replacement, https://www.kbb.com/obd-ii/p0505/, https://www.kbb.com/obd-ii/p0508, https://samarins.com/diagnose/p0505.html, https://s3.amazonaws.com/jeepwranglerjk2010/7c038b82.html, https://www.meineke.com/dictionary/idle-speed

### Uncertain for idle control codes

- The sources disagree on a typical warm idle, from 500 to 1,100 rpm. Some large engines idle near 500 rpm by design, so the low verdict says to check the owner's manual. A car whose own target sits near either edge can set the code inside the band, which the in-band verdict says.
- The engine computer raises the idle for the A/C, the headlights, a cold engine and a low battery. The test asks for the A/C and headlights off but cannot check them.
- The 20 s hold, the 300 to 2,000 rpm idle window, and the use of the average instead of the spread are inferred. The test does not judge a surging idle.
- The 70 °C warm floor comes from one maker's monitor (CHR). Some cars may still hold a raised idle at 70 °C.
- The AN P0505 and AN P0507 lists mix circuit and performance causes. The P0505 playbook ranks by KBB's "very common" and SAM's order instead.
- No fetched page gives a P0506 or a P0509 cost of its own.
- P0508 and P0509 are worded as circuit faults. YM describes them as the engine computer failing to correct the idle, so a car may set them with a sound circuit.

## Knock sensor codes

Fetched on 2026-12-18. These codes cover knock sensor A, P0325 to P0329, and knock sensor B, P0330 to P0334. The SAE table in `shared/obd/dtc/sae-generic-codes.csv` names them "Knock/Combustion Vibration Sensor A" and "Sensor B". The code pages call sensor A "knock sensor 1, bank 1 or single sensor" and sensor B "knock sensor 2, bank 2". The control system error, P0324, and sensor C, P032A to P032E, are not covered yet. No make-specific variants are included. Cause order follows the sources' page order, with "most common" or "top cause" only where a page says so.

More short names:

- ED = Edmunds code page, `https://edmunds.com/obd-dtc/<code>.html`
- YMS = YourMechanic knock sensor replacement service page, `https://www.yourmechanic.com/services/knock-sensor-replacement`

### AP. Sensor A and sensor B share each playbook

The pages for sensor A and sensor B list the same causes, costs and steps. The code's SAE meaning already names the sensor, so one playbook covers both sensors for each kind of fault. The circuit, low, high and intermittent codes, P0325, P0327 to P0329, P0330 and P0332 to P0334, share one playbook. The range or performance codes, P0326 and P0331, share the other. The range codes have their own playbook because YM P0331 says the code sets when the engine computer finds a knock that is "abnormally loud". KBB P0330 says of the circuit codes, "this isn't informing you that there are knocks occurring". IDX P0332 says the circuit code reports a circuit fault, not active knock.

### AQ. P0325, P0327 to P0329, P0330 and P0332 to P0334 knock sensor circuit

Causes, ranked:

1. A failed knock sensor. MB P0325 calls the sensor "the top cause of the fault". IDX P0332 lists it first among its "top causes". AN P0325, YM P0333, YM P0334 and AN P0332 list it first.
2. Wiring and the connector (all fetched pages). IDX P0332 lists a corroded or damaged harness and moisture in the sensor cavity among its top causes. SAM P0325 lists moisture, and says it has seen harnesses chewed by rodents "many times".
3. A sensor that is loose or overtightened. IDX P0332 says to "torque it to the manufacturer's figure, since a loose or over-torqued sensor can set the code on its own". YM P0329 lists a loose sensor. SAM P0325 says to tighten the bolt to the specified torque.
4. An engine that runs lean or hot, or an EGR fault. AN P0325 lists the cooling system and an "imbalanced supply of air and fuel". KBB P0330 lists a lean engine and the cooling system. YM P0332 and AN P0332 list a lean mixture, the cooling system and the EGR system. The playbook marks this cause "less often", because the circuit pages put the sensor and wiring first.
5. The engine computer. MB P0325 calls it "less likely". AN P0325 calls it "a very unlikely cause".

YM P0328 and YM P0329 also list wrong-octane fuel and low fuel pressure. YM P0329 lists internal engine faults first. The playbook keeps real knock in the range playbook, section AR, where the pages tie it to the code.

Drivability: YM P0325 says the code "is generally not a serious code" and that the engine computer "will retard timing to prevent damage in case the engine was knocking". AN P0325 lists acceleration lag and says the engine computer may enter safe mode. MB P0325 rates the code low. KBB P0330 says you can "often drive for a short period of time". ED P0325 says driving is "possible but not recommended".

First steps: check for other codes, clear the code and road test, inspect the wiring and connector, then test the sensor's resistance or voltage against the service manual (YM P0325, AN P0325, ED P0327, IDX P0332). YM P0333 calls replacing a sensor that is not faulty "the most common mistake". YM P0326 and YM P0332 warn against it too.

### AR. P0326 and P0331 knock sensor range or performance

Causes, ranked:

1. A failed knock sensor. RP P0326 lists it first. YM P0326 and YM P0331 list it.
2. Wiring and the connector, including an unplugged or wet connector. YM P0326 lists damaged wiring first and an unplugged connector third. YM P0331 lists the connector, an open circuit, a short and moisture.
3. Real knock. YM P0331 lists "using the incorrect fuel octane" first, and lists "cleaning out carbon deposits in the engine's cylinders" as a repair. AN P0325 says a knock "could also be due to regular fuel instead of premium fuel". YM P0328 lists wrong-octane fuel, a lean mixture and overheating. YM P0329 says "Oftentimes, this code will set if the improper octane of fuel is used." ED P0325 says to check for "excessive carbon deposits or faulty timing". IDX P0332 lists the wrong fuel grade, a lean mixture, overheating and EGR faults as causes of detonation.
4. A knock from inside the engine. YM P0331 says a deep knock may mean worn rod bearings. YM P0329 lists damaged valves and worn crank bearings.
5. The engine computer. YM P0331 calls it rare.

The playbook ranks the sensor and wiring first, as RP P0326 and YM P0326 do. YM P0331 alone ranks octane first. The fix starts with listening for a knock, as YM P0331 and YM P0328 say to do. YM P0326 says "Do not just replace the knock sensor."

### AS. Cost

| Item | Range | Source |
| --- | --- | --- |
| Knock sensor replacement | 417 to 589 (labor 291 to 427, parts 126 to 161) | RPE, updated 2026-09-03 |
| Knock sensor replacement | 250 to 450 | MB P0325 |
| Knock sensor replacement | 300 to 400 (AN P0325), 285 to 400 (AN P0332) | AN |
| Wiring or connector repair | 50 to 550 | MB P0325 |
| Knock sensor harness or connector | 15 to 70 | AN P0325, AN P0332 |
| Temperature sensor | 400 to 450 (AN P0325), 400 to 500 (AN P0332) | AN |
| EGR valve | 135 to 520 | AN P0332 |
| PCM update or replacement | 250 to 2,500 (MB P0325), 800 to 1,500 (AN P0332) | MB, AN |
| Diagnosis | 154.99 to 164.99, with a 50 credit | YM |

Settled range for both playbooks: 50 to 600, from a wiring repair (MB) to a sensor replacement (RPE, rounded up). An engine computer, a cooling or EGR repair, or internal engine work costs more and sits outside the range.

Intake manifold: SAM P0325 says the sensor is often under the intake manifold, and on V6 and V8 engines sits in the valley between the banks. YMS says the job may need the intake manifold removed when the service manual calls for it. IDX P0332 says GM LS-series V8s need the intake manifold removed, which is "several hours of work". No fetched page gives a cost for the manifold removal, so the fix names the extra labor and the range does not change.

### AT. Why these codes have no live test

Generic service 01 has no PID for the knock sensor's signal or for the knock retard. The CSS Electronics PID table lists none. PID 0x0E, timing advance, moves with rpm, load and coolant temperature, so a low reading at about one sample a second does not show that the knock sensor or its circuit failed. AN P0332 lists a basic knock sensor test that monitors the ignition timing, and YM P0325 checks the sensor with a scan tool while the engine is revved. Both are shop tests with the maker's data. The reasons that the app does not use timing advance are inferred, not sourced.

Sources: https://repairpal.com/OBD-II-Code-P0326, https://repairpal.com/estimator/knock-sensor-replacement-cost, https://www.autonationmobileservice.com/estimates/trouble-codes/p0325/, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0332, https://www.yourmechanic.com/article/p0325-obd-ii-trouble-code-knock-sensor-malfunction-sensor-1-bank-1-by-spencer-clayton, https://www.yourmechanic.com/article/p0326-obd-ii-trouble-code-knock-sensor-range-performance-bank-1-or-single-sensor-by-andrew-quinn, https://www.yourmechanic.com/article/p0328-obd-ii-trouble-code-knock-sensor-1-circuit-high-input-by-spencer-clayton, https://www.yourmechanic.com/article/p0329-obd-ii-trouble-code-knock-sensor-1-circuit-input-intermittent-bank-1-or-single-sensor-by-blake-griffin, https://www.yourmechanic.com/article/p0331-obd-ii-trouble-code-knock-sensor-2-circuit-range-performance-bank-2-by-valerie-johnston, https://www.yourmechanic.com/article/p0332-obd-ii-trouble-code-knock-sensor-2-circuit-low-input-bank-2-by-valerie-johnston, https://www.yourmechanic.com/article/diagnostic-trouble-code-dtc-p0333-knock-sensor-2-circuit-high-input-bank-2-by-valerie-johnston, https://www.yourmechanic.com/article/p0334-obd-ii-trouble-code-knock-sensor-2-circuit-input-intermittent-bank-2-by-valerie-johnston, https://www.yourmechanic.com/services/knock-sensor-replacement, https://www.kbb.com/obd-ii/p0330/, https://www.identifix.com/blogs/p0332-code-causes-diagnosis-and-quick-solutions/, https://samarins.com/diagnose/p0325.html, https://mechanicbase.com/trouble-code/p0325/, https://edmunds.com/obd-dtc/p0325.html, https://edmunds.com/obd-dtc/p0327.html, https://www.csselectronics.com/pages/obd2-pid-table-on-board-diagnostics-j1979

### Uncertain for knock sensor codes

- No page was fetched for P0330 with causes. AN's P0330 page held only links. P0330 follows KBB P0330, which covers the sensor B codes as a group.
- RP pages for P0325 and P0327 had no causes or costs.
- The circuit pages disagree on whether a lean or hot engine belongs in the list. AN P0325, KBB P0330, YM P0328, YM P0332 and AN P0332 list it. YM P0325, YM P0333, YM P0334, MB P0325 and IDX P0332 list only the sensor, its circuit and the engine computer.
- YM P0328 and YM P0329 list wrong-octane fuel for a circuit high and an intermittent code. The circuit playbook leaves fuel out and names a lean or hot engine instead. Real knock sits in the range playbook.
- The RPE average does not say whether it includes cars that need the intake manifold removed.
- The SAE table names sensors A and B, not banks. The code pages tie sensor B to bank 2. The playbooks do not name a bank.

## Transmission codes

Fetched on 2026-12-18. These codes cover the transmission control system, P0700, the input or turbine speed sensor, P0715 to P0718, the output speed sensor, P0720 to P0723, the gear ratio codes, P0730 to P0736, the torque converter clutch, P0740 to P0744, and shift solenoid A, P0750 to P0754. The SAE table in `shared/obd/dtc/sae-generic-codes.csv` names P0719 "Brake Switch B Circuit Low" and P0724 "Brake Switch B Circuit High", not speed sensor codes, so they get a brake switch playbook. P0701 to P0714, P0725 to P0729, P0737 to P0739, P0745 to P0749, and P0755 and later, are not covered yet. No make-specific variants are included. Cause order follows the sources' page order, with "most common" only where a page says so.

More short names:

- FIXD = FIXD code page, `https://www.fixdapp.com/blog/<code>-code/`
- CAR = Carista code page, `https://carista.com/pages/obd2-diagnostic-trouble-codes/<code>`
- CP = CarParts.com code article
- MBS = MechanicBase shift solenoid page, `https://mechanicbase.com/transmission/shift-solenoid/`

### AU. P0700 transmission control system, MIL request

P0700 names no fault of its own. CAR P0700 says the transmission module "has found a fault and asked the engine computer to turn on the check engine light", that "P0700 itself doesn't say what's wrong", and to "scan the TCM directly, because the real fault code is stored there". MB P0700 says to "scan the transmission module for its stored codes before replacing parts", with a scan tool "that communicates with the transmission control module". ED P0700 says a mechanic starts "by using a scan tool to read the fault codes from the TCM". The fix tells Otto to follow any other P07 code in the read first, because the app joins the codes of every control unit that answers the generic read, as `CarReadTest.codesFromTwoControlUnitsAreJoined` shows. When P0700 is alone, the transmission module's own code is not in the read, so a shop or a scan tool that reads that module must read it.

Causes, ranked:

1. Low or dirty fluid. AN P0700 lists it first. MB P0700 lists contaminated fluid. CAR P0700 lists low or contaminated fluid. AN, MB, OR, ED, FIXD and CAR P0700 all say to check the fluid's level and condition.
2. A failed shift solenoid. KBB, RP, MB and FIXD P0700 list it first. YM and AN P0700 list it.
3. A worn or sticking valve body (YM, MB, RP, FIXD and AN P0700).
4. Wiring and connectors at the transmission or its module (YM, AN, MB, FIXD and ED P0700).
5. A failed sensor. AN P0700 lists the transmission range sensor and the coolant temperature sensor. RP and KBB P0700 list the coolant temperature sensor.
6. Wear inside the transmission. MB P0700 lists a "bad transmission", FIXD a "faulty transmission", and OR P0700 mechanical wear.
7. The transmission module. KBB, YM, MB, FIXD and AN P0700 list it. KBB lists the engine computer "in rare cases". The playbook marks the module "less often", because most pages put fluid, solenoids and the valve body ahead of it.

Drivability: YM P0700 says the car "should not be driven if it is having trouble changing gears or it is stuck in one gear". AN and FIXD P0700 say to stop driving. MB P0700 rates it severe. KBB P0750 says to drive to a shop if it is safe, or use a tow truck. The playbooks say to drive gently and only as far as a shop, or tow it.

Fluid check: YM P0750 says to check the fluid by the maker's method, since some cars are checked in Park or Neutral and some dipsticks have hot and cold marks or none. It says low fluid usually means a leak. JERRY P0720 says metal shavings in drained fluid "may indicate internal damage to the transmission". YM P0751 and YM P0753 say burnt fluid points to a fluid change or internal wear.

### AV. P0715 to P0718 input or turbine speed sensor

Causes, ranked:

1. A failed input speed sensor. KBB P0715 calls the sensor or its circuit the most common cause. YM P0715, YM P0716 and FIXD P0715 list it first.
2. Wiring and the connector. YM P0715 lists both, and says "Some input speed sensor wiring can be damaged from transmission fluid leaks", so a new sensor may soon fail again if the leak is not fixed.
3. Low or dirty fluid. YM P0715 and YM P0716 list it. YM P0717 lists contaminated fluid. YM P0716 says to check the fluid's level and condition.
4. Debris on the sensor or a damaged reluctor ring (FIXD P0715).
5. A failed output speed sensor, shift solenoid or valve body (YM P0715, YM P0716, YM P0717, FIXD P0715).
6. The computer. KBB P0715 calls the PCM "very rare" and a "last resort". YM P0716 calls it rare.

Symptoms: YM P0715 lists hard or erratic shifting, or no automatic shifts. YM P0716 and YM P0717 list stalling when coming to a stop. Mistakes: YM P0716 and YM P0717 warn against replacing the speed sensor without a full diagnosis. FIXD P0715 says to check the reluctor ring and the sensor's resistance before replacing it.

### AW. P0720 to P0723 output speed sensor

Causes, ranked:

1. A failed output speed sensor. KBB P0720 calls a defective output or input speed sensor the most common cause. YM P0720, YM P0722 and YM P0723 list it first.
2. Wiring and connectors (KBB P0720, YM P0720, YM P0722, YM P0723, JERRY P0720).
3. Low or dirty fluid. JERRY P0720 lists it first. YM P0720, YM P0722, YM P0723 and KBB P0720 list it. KBB and YM P0720 say a technician checks the fluid.
4. A failed input speed sensor (YM P0720, YM P0723, KBB P0720, JERRY P0720).
5. A shift solenoid or the valve body (YM P0720, YM P0722, YM P0723, KBB P0720).
6. The computer. YM P0720 says "in very rare cases". KBB P0720 calls it less likely. JERRY P0720 calls it rare.

Symptoms: YM P0720 lists an erratic speedometer, harsh shifting and no shifting. YM P0723 lists "speedometer inaccuracy". YM P0720 says the car stays drivable in most cases. Mistakes: YM P0720 calls skipping diagnostic steps and replacing the sensor the most frequent error.

### AX. P0719 and P0724 brake switch B

YM P0719 says "The brake switch B circuit is part of the torque converter clutch system". It reports the brake pedal, so the engine computer can release the torque converter clutch and the cruise control. RP P0719 says the switch tells the engine computer that the brake pedal is pressed.

Causes, ranked:

1. The brake light switch, failed or misadjusted. YM P0719 calls a "defective brake lamp switch, or a blown lamp fuse" the most likely cause. YM P0724, RP P0719 and CP P0724 list the switch first.
2. A blown brake light fuse, or a bulb or socket (YM P0719, YM P0724, CP P0724).
3. Wiring and connectors (YM P0719, YM P0724, RP P0719, CP P0724).
4. The engine computer. YM P0719 says "only in very rare cases".

Symptoms: brake lights that do not come on or stay on, no torque converter lockup, and stalling when the car stops (YM P0719, YM P0724, CP P0724). YM P0724 says "The most common mistake here is assuming that the problem is with the transmission". The brake light check in the fix follows from these symptoms. It is inferred, not a step a page names.

### AY. P0730 to P0736 incorrect gear ratio

KBB P0731 covers P0731 to P0735 as one group. YM P0736 calls P0730 to P0735 related codes. One playbook covers all seven. RP P0731 and KBB P0730 say the code often means the transmission is slipping.

Causes, ranked:

1. Low, dirty or burnt fluid. YM P0730 lists dirty fluid first and low fluid second. YM P0731 lists it first. KBB P0731 calls fluid "One of the more common problems". JERRY P0730 lists dirty fluid first. YM P0736 says topping up or replacing the fluid is usually enough.
2. A failed shift solenoid (all fetched pages).
3. Wear inside the transmission. YM P0730 lists broken mechanical components. KBB P0730 lists mechanical issues. RP P0731 lists the forward clutch.
4. A blocked fluid passage or the valve body (YM P0730, YM P0736, RP P0731, KBB P0731, JERRY P0730).
5. The torque converter clutch (KBB P0730, YM P0730).
6. The transmission module. YM P0730, YM P0731 and JERRY P0730 list it. YM P0736 says a defective PCM is hardly ever the cause.

First steps: YM P0730 says "Prior to further diagnostic tests, the fluid in the transmission should be checked for quality." YM P0731 checks level and quality first. YM P0731 warns that an internal problem may be assumed when the cause is "a much simpler and less expensive issue". Drivability: KBB P0730 says "It's not recommended to drive with a P0730 code."

### AZ. P0740 to P0744 torque converter clutch

KBB P0741 calls P0740 to P0744 related codes for the same circuit. One playbook covers all five.

Causes, ranked:

1. A failed torque converter clutch solenoid. MB P0740, YM P0740, YM P0743, YM P0744 and CP P0742 list it first. AN P0740, AN P0741, YM P0741 and KBB P0741 list it.
2. Fluid. AN P0740 lists low, dirty or burnt fluid first. YM P0742 lists dirty and low fluid first, and says most cases come from debris that blocks the solenoid or the valve body. YM P0744 calls debris in the valve body one of the most common causes.
3. Wiring and connectors (MB P0740, AN P0740, AN P0741, YM P0741, YM P0742, YM P0744, KBB P0741, CP P0742). YM P0744 says the most common misdiagnosis is "overlooking malfunctions in the torque converter clutch wiring".
4. The torque converter or its clutch (MB P0740, YM P0740, YM P0743, YM P0741, AN P0740, AN P0741, CP P0742).
5. The valve body. KBB P0741 lists it first. AN P0741, YM P0741 and CP P0742 list it.
6. The coolant temperature sensor (YM P0741, KBB P0741, AN P0741), and the transmission or engine computer (all fetched pages but YM P0742).

Symptoms: YM P0741 lists higher fuel use and stalling after high speed. YM P0742 and YM P0743 list an overheating transmission, slipping and stalling at idle or at stops. Mistakes: YM P0741 says "It is common for the torque converter to be replaced when a faulty TCC solenoid or valve body is the actual problem." YM P0742 and YM P0743 say the same of solenoids and torque converters. First steps: MB P0740 and AN P0740 check other codes, then the fluid, then the wiring and the solenoid's resistance.

### BA. P0750 to P0754 shift solenoid A

Causes, ranked:

1. A failed shift solenoid A. YM P0750 and YM P0751 list it first. YM P0753 calls it the most common cause.
2. Low or dirty fluid. KBB P0750 calls fluid problems "some of the most common causes". YM P0750, YM P0751 and YM P0753 list it.
3. Wiring and connectors (YM P0750, KBB P0750).
4. A blockage or the valve body (YM P0750, YM P0751, YM P0753, KBB P0750).
5. Wear inside the transmission. YM P0751 and YM P0753 list mechanical failure. KBB P0750 lists the transmission pump.
6. The computer. KBB P0750 calls it very rare. YM P0751 calls the PCM and TCM rare.

Solenoid A and the first to second shift: KBB P0750 says solenoid A switches between first and second gear. YM P0753 names it the "1-2 Shift Solenoid". The fix says "on many cars", because the letter is the maker's choice. Limp mode: KBB P0750 says some cars hold about 35 mph in limp mode. MBS says limp mode keeps the transmission from shifting above third gear. YM P0750 says to fix a leak and fill the fluid before repairing the solenoid or valve body. YM P0751 says "Most commonly, mechanics will replace shift solenoid A without conducting a full diagnosis." MBS says some cars need the valve body removed or replaced to reach the solenoids.

### BB. Cost

| Item | Range | Source |
| --- | --- | --- |
| Fluid top-off | 50 to 200 | FIXD P0700 |
| Fluid change | 75 to 250 (MB P0700), 50 to 350 (MB P0740), 120 to 510 (AN P0700), 300 to 510 (AN P0740) | MB, AN |
| Fluid and filter change | 430 to 510 | AN P0741 |
| Input or output speed sensor | 100 to 300 each | FIXD P0715 |
| Output speed sensor replacement | 330 to 380 | JERRY P0720 |
| Vehicle speed sensor replacement | 395 to 506 (labor 217 to 318, parts 179 to 188) | RPE, updated 2026-09-03 |
| Speed sensor wiring | 100 to 1,000 | FIXD P0715 |
| Brake light switch replacement | 109 to 146 (labor 61 to 89, parts 49 to 57) | RPE, updated 2026-09-03 |
| Shift solenoid | 150 to 650 (MB P0700), 250 to 600 (AN P0700), 100 to 350 or 50 to 150 (MBS) | MB, AN, MBS |
| Shift solenoid pack | 300 to 600 | MBS |
| Torque converter clutch solenoid | 55 to 555 (MB P0740), 85 to 250 (AN P0741), 85 to 270 (AN P0740) | MB, AN |
| Valve body | 300 to 1,000 (MB P0700, AN P0700, AN P0741), 500 to 1,000 (MBS) | MB, AN, MBS |
| Torque converter | 450 to 1,550 (MB P0740), 600 to 1,000 (AN P0741), 600 to 2,000 (AN P0740), 600 to 1,500 (FIXD P0715) | MB, AN, FIXD |
| Transmission module | 250 to 2,500 (MB P0700), 400 to 1,500 (AN P0700), 750 to 808 (FIXD P0700) | MB, AN, FIXD |
| Rebuilt or replaced transmission | 550 to 5,000 (MB P0700), 1,250 to 5,500 (MB P0740), 1,800 to 4,500 (FIXD P0715), 2,500 to 9,000 (AN P0700), 2,500 to 7,500 (AN P0741) | MB, FIXD, AN |
| Diagnosis | 154.99 to 164.99, with a 50 credit (YM), 75 to 150 (FIXD, JERRY) | YM, FIXD, JERRY |

Settled ranges:

- P0700 and the gear ratio codes: 50 to 5,500, from a fluid top-off (FIXD) to a rebuilt or replaced transmission (MB P0740). The cause is not known until the module is read, and wear inside is a ranked cause, so the range runs to a rebuild. AN's 9,000 for a new transmission sits outside the range.
- Both speed sensors: 100 to 510, from a sensor (FIXD) to the RPE vehicle speed sensor average, rounded up. A wiring repair can reach 1,000 (FIXD).
- Brake switch B: 100 to 150, the RPE brake light switch average, rounded out. A fuse or bulb costs less.
- Torque converter clutch: 50 to 2,000, from a fluid service (MB P0740) to a torque converter (AN P0740). A rebuild sits outside the range, and the fix says so.
- Shift solenoid A: 50 to 1,000, from a fluid service (MB P0740) to a valve body (MB P0700, AN P0700). A rebuild sits outside the range, and the fix says so.

### BC. Why these codes have no live test

Generic service 01 has no PID for the transmission fluid temperature, the turbine or input shaft speed, the output shaft speed, or the torque converter clutch. The CSS Electronics PID table lists none. It lists PID 0xA4, "Transmission actual gear", as a ratio. The app does not read it, and a ratio alone cannot show which gear is wrong without the maker's ratio for each gear. These reasons are inferred, not sourced. Most transmission data comes from the maker's own service 22 reads, which the app does not use.

Sources: https://www.kbb.com/obd-ii/p0700, https://www.kbb.com/obd-ii/p0715/, https://www.kbb.com/obd-ii/p0720, https://www.kbb.com/obd-ii/p0730, https://www.kbb.com/obd-ii/p0731, https://www.kbb.com/obd-ii/p0741/, https://www.kbb.com/obd-ii/p0750/, https://www.yourmechanic.com/article/p0700-obd-ii-trouble-code-transmission-control-system-malfunction-by-spencer-clayton, https://www.yourmechanic.com/article/p0715-obd-ii-trouble-code-input-turbine-speed-sensor-circuit-malfunction-by-logan-utsman, https://www.yourmechanic.com/article/p0716-input-turbine-speed-sensor-circuit-range-performance-by-yourmechanic, https://www.yourmechanic.com/article/p0717-obd-ii-trouble-code-input-turbine-speed-sensor-no-signal, https://www.yourmechanic.com/article/p0719-obd-ii-trouble-code-torque-converter-brake-switch-b-circuit-low-by-yourmechanic, https://www.yourmechanic.com/article/p0720-obd-ii-trouble-code-output-speed-sensor-circuit-malfunction-by-brady-klopfer, https://www.yourmechanic.com/article/p0722-obd-ii-trouble-code-output-speed-sensor-no-signal-by-yourmechanic, https://www.yourmechanic.com/article/p0723-obd-ii-trouble-code-output-speed-sensor-malfunction-by-valerie-johnston, https://www.yourmechanic.com/article/p0724-obd-ii-trouble-code-torque-converter-brake-switch-b-circuit-high-by-valerie-johnston, https://www.yourmechanic.com/article/p0730-obd-ii-trouble-code-incorrect-gear-ratio-by-ian-swan, https://www.yourmechanic.com/article/p0731-obd-ii-trouble-code-gear-1-incorrect-ratio-by-yourmechanic, https://www.yourmechanic.com/article/p0736-obd-ii-trouble-code-reverse-incorrect-gear-ratio-by-valerie-johnston, https://www.yourmechanic.com/article/p0421-obd-ii-trouble-code-torque-converter-clutch-circuit-malfunction-by-andrew-quinn, https://www.yourmechanic.com/article/p0741-obd-ii-trouble-code-torque-converter-clutch-circuit-performance-or-stuck-off-by-jamahl-walker, https://www.yourmechanic.com/article/p0742-obd-ii-trouble-code-torque-converter-clutch-circuit-stuck-on-by-valerie-johnston, https://www.yourmechanic.com/article/p0743-obd-ii-trouble-code-torque-converter-clutch-circuit-electrical-by-yourmechanic, https://www.yourmechanic.com/article/p0744-obd-ii-trouble-code-torque-converter-clutch-circuit-intermittent, https://www.yourmechanic.com/article/p0750-obd-ii-trouble-code-shift-solenoid-a-malfunction-by-spencer-clayton, https://www.yourmechanic.com/article/diagnostic-trouble-code-dtc-p0751-shift-solenoid-a-performance-or-stuck-off-1-2-shift-solenoid-valve-performance-by-yourmechanic, https://www.yourmechanic.com/article/p0753-obd-ii-trouble-code-shift-solenoid-a-electrical-1-2-shift-solenoid-circuit-electrical-by-valerie-johnston, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0700, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0740, https://www.autonationmobileservice.com/i/estimates/trouble-codes/p0741, https://repairpal.com/OBD-II-Code-P0700, https://repairpal.com/OBD-II-Code-P0731, https://repairpal.com/OBD-II-Code-P0719-brake-switch-b-circuit-low, https://www.repairpal.com/estimator/vehicle-speed-sensor-replacement-cost, https://repairpal.com/estimator/brake-light-switch-replacement-cost, https://mechanicbase.com/?p=19088, https://mechanicbase.com/trouble-code/p0740/, https://mechanicbase.com/transmission/shift-solenoid/, https://www.fixdapp.com/?p=4505, https://www.fixdapp.com/blog/p0715-code/, https://getjerry.com/car-repair/what-does-engine-code-p-zero-seven-two-zero-mean, https://www.getjerry.com/car-repair/what-does-engine-code-p-zero-seven-three-zero-mean, https://www.getjerry.com/car-repair/p-zero-seven-hundred-engine-code, https://edmunds.com/obd-dtc/p0700.html, https://carista.com/pages/obd2-diagnostic-trouble-codes/p0700, https://www.oreillyauto.com/check-engine-light-code-p0700, https://www.carparts.com/blog/p0742-code-torque-converter-clutch-circuit-stuck-on/amp/, https://www.carparts.com/blog/p0724-code-brake-switch-b-circuit-high/, https://www.csselectronics.com/pages/obd2-pid-table-on-board-diagnostics-j1979

### Uncertain for transmission codes

- CAR is a scan tool maker's page. MB and ED say the same thing about reading the transmission module, so the P0700 fix does not rest on CAR alone.
- No fetched page says whether a separate transmission module answers the generic code read on a given car. The P0700 fix covers both cases: follow another P07 code when the read shows one, and have the module read when it does not.
- RP pages for P0715, P0720, P0736 and P0740, and AN pages for P0715, P0720, P0730 and P0750, held no causes or costs.
- No fetched page gives a P0716, P0718, P0721 or P0754 cause list. They follow the other codes for the same part.
- The speed sensor range uses the RPE vehicle speed sensor average. RPE has no separate input or output shaft sensor estimate, and it does not say which sensor it prices.
- The torque converter clutch codes share one playbook, though P0742, stuck on, ties more often to stalling at stops. The fix names both the stuck-off and the stuck-on symptoms.
- KBB P0750 calls fluid the most common cause of P0750, while YM P0753 calls the solenoid the most common cause of P0753. The playbook ranks the solenoid first, as YM P0750 and YM P0751 do, and the fix checks the fluid first, since it is the cheaper check.
- P0730 lists rebuild costs from other codes' pages. No fetched page gives a cost for P0730 to P0736 themselves.

## Maker playbooks

A maker playbook covers a code from a maker's own range, such as P1, for one family in `MakerFamily`. `Playbooks.forCar` uses it only when the car's make is in that family, since another maker gives the same number a different meaning. Ford's P1281, for example, is an injection control pressure fault. Pages were fetched on 2026-12-20. The Honda and Mazda maker playbooks have [their own source page](honda-mazda-suzuki-sources.md).

### BD. Chrysler P1281 engine is cold too long

OBDA says the code sets when the engine runs for more than 20 minutes and the computer never sees the coolant rise above 176 °F (80 °C). It lists a thermostat stuck open, high resistance in the coolant temperature sensor circuit, a failed sensor, and low coolant or the wrong mix. It prices the repair at $80 to $310. CF names the thermostat as the likely cause and replaces it. The playbook reuses the P0128 thermostat test, since both codes mean that the coolant stays too cold.

The 20 minutes do not hold for every car. A 2CarPros mechanic gives Chrysler's own rule for [a 2003 Liberty](https://2carpros.com/questions/jeep-liberty-2003-jeep-liberty-code-p1281): the code sets when the coolant does not reach 181 °F (83 °C) after 3 minutes to one hour of driving, depending on the load and the starting temperature. The same rule says that extreme cold alone can set it. The playbook now says so.

### BE. Chrysler P1282 fuel pump relay control circuit

RPC says the code sets when, with the key on and the battery above 10.5 V, the computer sees an unexpected voltage on the fuel pump relay control circuit. It lists the control circuit open or shorted to ground, the relay's power circuit open, a failed relay, and the computer. A 2CP answer on a 1998 Cherokee checks for 12 V at the relay socket with the relay pulled and the key on, then the control wire. No fetched page gives a cost. The range runs from a relay alone to an hour of wiring work, and it is inferred. Generic service 01 has no PID for the relay, so the code has no live test.

Sources: https://obdadvisor.com/codes/code/jeep-p1281 (OBDA), https://www.cherokeeforum.com/f5/p1281-code-16096/ (CF), https://repairpal.com/p1282-engine-code-283 (RPC), https://2carpros.com/questions/jeep-cherokee-1998-jeep-cherokee-manufacturing-code-error-p1282-quotfue (2CP)

### BF. BMW codes, shared sources

BMW's P1 codes for the E36 and E46 were added on 2026-12-21. The titles come from [the maker code tables](maker-codes.md). These sources back more than one section:

- TRAIN = [BMW technical training documents](https://archive.org/details/BMWTechnicalTrainingDocuments) for the MS41, MS42, MS43, and M5.2.1 engine computers, with BMW's own OBD fault list for model year 2001.
- SAG = BMW service information 11 05 02 (888), "Failure of secondary air system (fault analysis guide)", from 2002 and 2004, as a [copy of BMW's TIS](https://workshop-manuals.com/bmw/3_series_e36/m3_s52_sal/1_service_information/11__engine_(s52)/3_si__failure_of_secondary_air_system_(fault_analysis_guide)_e34_e36_e38_e39_e46_e52_e/).
- BEI = Beisan Systems, which repairs VANOS units, on [the VANOS seals](https://beisansystems.com/?p=120) and [the S54 solenoid pack](https://beisansystems.com/?p=130).
- CHART = BMW's chart of its P1 codes in the 2003 325i manual, one page for each range, such as [P1400 to P1420](https://charm.li/BMW/2003/325i%20Sedan%20%28E46%29%20L6-2.5L%20%28M54%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/BMW%20Specific%20Diagnostic%20Trouble%20Codes/P1400%20-%20P1420/).
- LIST99 = BMW's list of every code on [the 1999 328i](https://charm.li/BMW/1999/328i%20%28E46%29%20L6-2793cc%202.8L%20DOHC%20%28M52%20TU%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/P1476/), with BMW's own fault numbers. LIST01 is the same list for [the 2001 330i](https://charm.li/BMW/2001/330i%20Sedan%20%28E46%29%20L6-3.0L%20%28M54%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/P1523/).

The second pass of the [fact-check](fact-check-2026-12-21.md#entries-that-landed-the-same-day) read CHART and both lists on 2026-12-22 and corrected the sections below.

TRAIN says that a "final stage" fault means a short to ground, a short to battery, or a disconnected wire. That is the basis for every playbook that says "an open or a short in the circuit". The computer is last in those playbooks, and that rank is inferred.

These codes reuse the playbook of the generic code with the same meaning, with its causes, test, and cost:

| BMW codes | Playbook |
| --- | --- |
| P1083, P1085 | P0171, too lean |
| P1084, P1086 | P0172, too rich |
| P1174, P1175, P1188, P1189 | P0170, fuel correction on one bank |
| P1340, P1341 | P0300, misfires on several cylinders |
| P1342 to P1359 | P0301, a misfire on one cylinder |
| P1396 | P0336, crankshaft sensor signal |
| P1422 | P0441, purge flow |
| P1438 to P1440 | P0443, purge valve circuit |

P1341 and the odd codes from P1343 to P1359 mean a misfire with the fuel cut off. TRAIN says that the computer shuts the injector off to protect the converter.

### BG. P0170 and P0173, and BMW P1174, P1175, P1188, P1189 fuel correction

The titles do not say lean or rich, so the playbook runs the fuel trim test first. TRAIN gives separate check lists for lean and rich. The cost reuses P0171 and P0172.

P0170 and P0173 had no playbook until 2026-12-22. LIST99 has both of them and neither P0171 nor P0174, so an E46 from 1999 or 2000 reports a mixture fault with P0170, P0173, P1188, or P1189.

### BH. BMW P1421, P1423, P1432 secondary air flow, and P1413, P1414, P1420, P1453 its circuits

SAG says that the pump is usually not the part at fault, and that the check valve or the relay is. It says that the check valve is open between 2.5 and 105 seconds after the start, and that exhaust that passes a bad check valve can damage the pump. BMW found bad vacuum hoses to that valve on some E46s, in [two bulletins](bmw-e36-e46.md#bulletins), and a third, [SI B12 44 06](https://charm.li/BMW/2004/325i%20Sedan%20%28E46%29%20L6-2.5L%20%28M56%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Emissions%20-%20MIL%20ON%2FCode%202761%20Stored%20in%20DME%20memory/), says to fit a new hose dry. The advice for a valve with no small hose comes from [the E46 owner reports](bmw-e36-e46.md#owner-reports).

[CHART](https://charm.li/BMW/2003/325i%20Sedan%20%28E46%29%20L6-2.5L%20%28M54%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/BMW%20Specific%20Diagnostic%20Trouble%20Codes/P1400%20-%20P1420/) says that P1413 and P1414 are the circuit of the pump relay. P1422 left this section on 2026-12-22. BMW's lists for [the 2007 M5](https://charm.li/BMW/2007/M5%20%28E60%29%20V10-5.0L%20%28S85%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1422/) and [the 2006 760Li](https://charm.li/BMW/2006/760Li%20%28E66%29%20V12-6.0L%20%28N73%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1422/) call it a test of the fuel tank's purge system.

RPE gives $256 to $322 for a check valve on a 325xi and $622 to $850 on a 645Ci. ECS Tuning lists pumps from $202 to $585. The low end of $25, for one hose, is inferred, because the page that gave it needs a BMW CCA membership. The circuit range, $20 to $250, is inferred from a relay and an hour or two of wiring work.

### BI. BMW P1475 to P1477, P1441 to P1443, P1470 leak check pump, and P1434, P1444 to P1452, P1472, P1473 leak check module

TRAIN describes both systems. The older pump runs on engine vacuum, and BMW replaces its blocked T fitting with part 11 72 1 439 973 on the M52TU. The later module, the DMTL, has an electric motor. BMW's fault list asks for a check for pinched hoses. That fits P1476 on other cars. On the 1999 and 2000 sixes, LIST99 and [CHART](https://charm.li/BMW/2003/325i%20Sedan%20%28E46%29%20L6-2.5L%20%28M54%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/BMW%20Specific%20Diagnostic%20Trouble%20Codes/P1464%20-%20P1477/) say that P1476 is the switch inside the pump.

BMW's [SI B16 02 02](https://charm.li/BMW/2001/330i%20Sedan%20%28E46%29%20L6-3.0L%20%28M54%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Emissions%20-%20Evaporative%20Emission%20Fault%20Diagnostics/) says that most of the modules that dealers replaced were good, and that moisture can set the fault once. So the playbook clears the code first, and asks for BMW's own test before a new module. P1434 is a fault of the module's pump on [the 2009 328i](https://charm.li/BMW/2009/328i%20Sedan%20%28E90%29%20L6-3.0L%20%28N52K%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Manufacturer%20Code%20Charts/2A17/2A17%20-%20P1434%20%28DME%29/).

An E53 owner with P1447 says that most threads on the code end with a [new module](https://xoutpost.com/x5-e53-forum/99279-print.html). For [another owner](https://xoutpost.com/x5-e53-forum/107332-print.html) the code came back after a used module, so the playbook checks the connector and the wires first. On a 1999 528i, a new pump did not clear P1477, so the pump comes last. BimmerWorld lists the module at $224.99. The upper limit of $500 adds inferred labor.

### BJ. BMW P1500 to P1510 and P1550 idle control valve

TRAIN lists the checks: dirt in the valve and its passages, the gasket, the mounting, the hose clamps, and the resistance of the windings. The codes for a stuck valve reuse the P0505 idle test. On a 1998 M Roadster with P1505, a 2CarPros owner fitted a new valve and the code came back, so the circuit playbook checks the wiring first. The cost reuses P0505.

### BK. BMW P1511 to P1513 and P1593 DISA circuit

[ECS Tuning](https://blog.ecstuning.com/bmw-m54-disa-valve-installation-instructions/) says that the pin of the flap can slip out and get pulled into the engine. Two Z4 Forum threads describe [the rattle](https://z4-forum.com/threads/m54-disa-valve.123109/) and [the wiring and the flat O-ring](https://z4-forum.com/threads/p1511-code-after-changing-disa-valve.121792/).

Those pages are about the older vacuum unit. BMW's page for [the 2009 328i](https://charm.li/BMW/2009/328i%20Sedan%20%28E90%29%20L6-3.0L%20%28N52K%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1511/2AA8%20-%20P1511%20%28DME%29/) names an electric motor and checks its power and wiring, so the playbook limits the spring-back test to older cars. That limit is inferred. BimmerWorld says that [the manifold with two electric DISA valves](https://www.bimmerworld.com/Intake-Fuel/Intake-Systems/E90-330i-N52-Intake-Manifold-BMW-11617559523.html) came on the 2006 330i, and that among the 328i models only the SULEV cars have it, so the playbook names the 330i. BimmerWorld lists the unit at $132.46. The upper limit of $500 adds inferred labor.

### BL. BMW P1313, P1317, P1397, P1519, P1520, and P1522 to P1534 VANOS

BEI names P1397, P1520, P1523, P1525, and P1531, and gives the worn seals, the exhaust camshaft sensor, and the cracked solder joints in the solenoid pack. TRAIN says that VANOS runs on engine oil pressure and stops when a camshaft sensor fails. The upper cost reuses the generic camshaft timing playbook.

Three meanings changed on 2026-12-22:

- [CHART](https://charm.li/BMW/2003/325i%20Sedan%20%28E46%29%20L6-2.5L%20%28M54%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/BMW%20Specific%20Diagnostic%20Trouble%20Codes/P1313%20-%20P1347/) calls P1313 and P1317 the plausibility of the camshaft actuators, which are the VANOS units. They used to share the camshaft sensor playbook.
- P1519, P1520, and P1522 are about VANOS on the M52, S52, and M62, in LIST99. On the 2006 750i, BMW uses [P1519](https://charm.li/BMW/2006/750i%20%28E65%29%20V8-4.8L%20%28N62TU%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1519/), [P1520](https://charm.li/BMW/2006/750i%20%28E65%29%20V8-4.8L%20%28N62TU%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1520/), and [P1522](https://charm.li/BMW/2006/750i%20%28E65%29%20V8-4.8L%20%28N62TU%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1522/) for the oil condition sensor.
- P1523, P1524, and P1525 are the circuit of the intake VANOS solenoid on the M54, in LIST01. Only LIST99, for the M52TU, calls P1523 an exhaust unit that is stiff or jammed.

### BM. BMW P1619, P1620, P1622 thermostat heater

"MAP" in these titles means the map-controlled thermostat, not the MAP sensor. TRAIN says that the computer heats the thermostat to open it early, that it opens on its own at 103 °C, and that BMW's fault 123 covers its circuit. Owners cleared [P1622](https://www.zroadster.org/threads/7b-activation-map-cooling-odbii-p1622.79567/) with a thermostat, and an [Xoutpost thread](https://xoutpost.com/x5-e53-forum/101497-fault-code-p1619-print.html) covers P1619. The cost reuses P0128.

### Uncertain for BMW codes

- A forum post and [CHART](https://charm.li/BMW/2003/325i%20Sedan%20%28E46%29%20L6-2.5L%20%28M54%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/BMW%20Specific%20Diagnostic%20Trouble%20Codes/P1421%20-%20P1448/) disagree on the bank that P1423 names. The titles follow CHART, which gives bank 2 for P1421 and bank 1 for P1423.
- No page prices BMW's circuit repairs. Those ranges are inferred.
- The order of causes follows TRAIN and SAG where they give one. In the circuit playbooks, the order is inferred.

## BN. Fuel trims: direction, cold engines, and cars without a MAF sensor

Fetched on 2026-12-23.

- Direction: [aa1car](https://www.aa1car.com/library/what_is_fuel_trim.htm) and [Motor](https://www.motor.com/wp-content/uploads/Fuel-Trimming-Diagnostic-Time-Sept-2006.pdf) say that a positive trim adds fuel because the mixture reads lean, and a negative trim takes fuel away because it reads rich. Motor puts the ideal within 5 %, which is where Otto starts to name a side. The 10 % limit of normal stays.
- Cold engines: Motor says that the computer sets the first injector pulse from inputs that include the coolant temperature, and trims correct that pulse. So the fuel planned for a cold engine is not in the trim. No page read says that a thermostat stuck open raises the trim. One owner on [HP Tuners](https://forum.hptuners.com/showthread.php?p=788126) logged about +10 % at a cold idle and near 0 % above 170 °F, so a cold engine can do it. Otto therefore calls it not the usual cause and asks for a second look with the engine warm. A coolant sensor that reads wrong can still move the trims: Motor's [2014 CR-V](https://www.motor.com/magazine-summary/running-hot-cold-cts-diagnosis-march-2020/) ran +17 % with a bad radiator sensor.
- Cars without a MAF sensor: [Vehicle Service Pros](https://www.vehicleservicepros.com/service-repair/the-garage/article/21183342/fuel-trim-for-diagnostics) says that a vacuum leak on a speed-density engine raises the idle and does not shift the trims. Owners of the Jeep 4.0, which is such an engine, still trace lean codes to leaks. So Otto keeps the leak as a cause there. That it moves the trims less, not that it leaves them alone, is inferred from the two. That the lean of an exhaust leak clears at the rpm hold is not sourced, so the text says "possibly".
- The app takes a car for one without a MAF sensor when it does not report PID 0x10. That is inferred, so the text says "most likely". An owner on [Cherokee Forum](https://www.cherokeeforum.com/f2/no-maf-sensor-89277/) says that the Jeep 4.0 has a MAP sensor and no MAF sensor.
