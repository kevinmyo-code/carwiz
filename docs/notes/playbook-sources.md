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
| Normal warm coolant | 194 to 221 F (90 to 105 C) | Samarins |
| Normal warm coolant | 195 to 220 F (90 to 105 C) | EngineerFix |
| Normal warm coolant | about 200 F | AAA, KBB, YM |
| Operating range, AN | 195 to 220 F (90.5 to 104 C) | AN P0128 |
| ECT target in RP's P0128 procedure | above about 160 to 170 F within 15 minutes | RP P0128 |
| Warm-up to regulated temperature | about 5 to 10 minutes of driving | EngineerFix |
| Warm-up for decent heater output in many new cars | up to 20 to 25 minutes | Samarins |
| RP code set rule | fails on two consecutive startups | RP P0128 |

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
- Wideband catalyst cutoffs (PR 412): a front lambda swing of at least 0.02, a rear swing under 0.2 V for storing, and 0.5 V or more for worn. No source gives these numbers, and no real car has run them yet. Treat them as unvalidated until a drive on Kevin's F-150 3.5 EcoBoost.
