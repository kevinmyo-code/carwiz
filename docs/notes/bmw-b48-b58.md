# BMW B46, B48, and B58 knowledge

Some of the owner's friends drive BMWs with the B46 or B48 2.0 liter turbo four or the B58 3.0 liter turbo six. This note says what Otto knows about those cars, where each fact comes from, and what was left out. Written 2026-12-21.

BMW sells the US four as the B46 and much of the world gets the B48. The two share their design, and BMW's US bulletins use both names, so Otto treats them as one engine.

The rules for each entry are in [playbook variants](playbook-variants.md) and [repair guides](repair-guides.md). How the app reads BMW's own codes is in [BMW fault memory](bmw-fault-memory.md).

## Which cars have these engines

`BmwBSeriesCars.kt` holds the sets by the model names that vPIC, NHTSA's VIN decoder, gives. vPIC gives 2.0 or 3.0 liters and no engine code, so the model and year must do the rest.

| Set | Cars |
| --- | --- |
| `B46_B48_CARS` | 230i, 330i, 430i, and 530i from 2017. 228i and M235i Gran Coupe from 2020. X1 from 2016, X2 and X3 from 2018, X4 and Z4 from 2019, each with the 2.0 liter engine. |
| `B58_CARS` | 340i and 740i from 2016. 440i, 540i, and M240i from 2017. M340i and 840i from 2020, M440i from 2021. X3 from 2018, X4, X5, and X7 from 2019, X6 and Z4 from 2020, each with the 3.0 liter gasoline engine. |
| `FIRST_B58_CARS` | The B58 cars with the first version of the engine, which ended between 2019 and 2021, depending on the model. |
| `B58_CARS_AND_SUPRA` | The B58 cars and the Toyota GR Supra 3.0 from 2020. |

These cars share a name or an engine size with the sets and stay out of them:

- The 2016 328i, 428i, and 228i have the N20 or N26 four. The 335i, 435i, and 2016 M235i have the N55 six.
- The 320i stays out for every year. BMW's own US data sheet for the 2017 320i lists the N20, and vPIC shows no difference between the years.
- The 2018 X4 M40i has the N55. The B58 leak map listed it before, and no longer does.
- The X5 40e has the N20, and vPIC gives it 2.0 liters. No X5 is in the four-cylinder set.
- The 330e, 530e, and 740e are plug-in hybrids. They get only the bulletins that name them, and no owner reports.
- The 640i Gran Turismo has the B58, but the older 640i has the N55 with the same name and size, so it stays out.
- The X3 M and X4 M have [the S58](https://www.bimmerpost.com/goodiesforyou/docs/ST1926-S58-Engine.pdf), which takes another oil and filter. vPIC calls them plain `X3` and `X4` with 3.0 liters, and only the trim tells them apart, so `B58_CARS` leaves those trims out.

vPIC decodes some 2023 and 2024 M340i VINs as `340i`, such as the pattern 3MW49FF0 with 2023. `M340I_BY_EITHER_NAME` covers both names.

## Findings from BMW bulletins

`BmwBSeriesBulletinVariants.kt` holds 25 findings from 32 bulletins. Each PDF was read between 2026-12-20 and 2026-12-22. The [second pass of the fact-check](fact-check-2026-12-21.md#entries-that-landed-the-same-day) then checked each finding against its PDF, and added the free recalls and warranties that were missing. Every generic P code in this table is inferred, because the bulletins name BMW's own codes or only a symptom. Where the bulletin has a build date limit, the finding says it aloud.

| Bulletin | Cars | Generic codes, inferred | What the bulletin confirmed |
| --- | --- | --- | --- |
| [SI B01 03 24](https://static.nhtsa.gov/odi/tsbs/2026/MC-11035497-0001.pdf), SI B01 04 19 (11008102), SI B01 04 24 (11009011), [SI B01 01 26](https://static.nhtsa.gov/odi/tsbs/2026/MC-11032729-0001.pdf), [SI B01 14 25](https://static.nhtsa.gov/odi/tsbs/2026/MC-11032734-0001.pdf), and [SI B01 13 25](https://static.nhtsa.gov/odi/tsbs/2025/MC-11024201-0001.pdf) | Most B46, B48, and B58 cars from 2016 to 2025, split by model and year, and the plug-in hybrids. vPIC calls the 640i xDrive Gran Turismo `640xi`. | P0171, P0441 | The purge valve warranty of 15 years or 150,000 miles, the hard start, the rough idle, and the metallic noise |
| SI B13 04 20 (10176363) and [SI B01 02 24](https://static.nhtsa.gov/odi/tsbs/2024/MC-11000578-0001.pdf) | 2016 to 2019 cars built up to March 2019 | P0171, P0441 | The reed inside the purge valve breaks, with loud clicking. The second bulletin extends the warranty of these valves to 15 years or 150,000 miles. |
| SI B01 09 21, Rev 03 of July 2026 (11035498) | X3 2018-2020, X4 2019-2020, 530i 2017-2020, 540i 2018-2020 | P0442, P0456 | The leak detector (NVLD) warranty of 15 years or 150,000 miles. [SI B16 02 18](https://static.nhtsa.gov/odi/tsbs/2018/MC-10135030-9999.pdf) also replaces its temperature sensor for free on an X3 or 5 Series built from March 9, 2016 to October 20, 2017. |
| SI B16 03 22 (10227547) | X3 and X4 built up to March 10, 2021 | P0441 | The vent line in the tank comes loose and fuel reaches the canister |
| [SI B01 14 23](https://static.nhtsa.gov/odi/tsbs/2023/MC-10245365-0001.pdf) (10245365) | The first B58: M240i 2017-2021, 340i 2016-2018, 440i 2017-2020, 540i and 740Li to 2019, X3 M40i 2018-2019, X4 M40i 2019. BMW checks each car by VIN. | P0171, P0172, P0300, P0306 | The rubber diaphragm in the crankcase vent valve splits, with smoke after a cold start, a whistle at idle, and a cylinder 6 misfire. A crankcase vacuum of 100 millibars instead of 50 proves it. BMW fits kit 11 12 1 025 447 and extended the warranty to 15 years or 150,000 miles. |
| SI B11 07 17 (10161546) | B46 cars built up to July 15, 2018 | P0172 | Fuel vapor that a cool engine does not draw off after short winter trips, and a check that was too sensitive |
| SI B12 08 18 (10136333) | B46 and B58 cars built up to March 14, 2018. It names no B48. | P0011, P0012, P0014 to P0017 | The two software versions that log false VANOS faults |
| SI B12 28 16 (10146784) | Cars built up to July 31, 2016 | P0046, P0299 | Noise in the engine sensor harness upsets the wastegate signal |
| SI B11 04 24 (11008988) | All-wheel-drive M340i, M440i, and M240i built before June 1, 2024 | P0046, P0299 | The wastegate lever rusts and binds, and a binding lever means a new turbo |
| SI B01 02 25 (11018562) | X2 M35i 2019-2022 and M235i Gran Coupe 2020-2023 | P0046, P0299 | The wastegate controller warranty of 15 years or 150,000 miles |
| SI B01 07 21 (10199286) | 530e 2018-2020 | P0045, P0046, P0299 | The wastegate motor loses contact at its plug. An open software campaign, SI B12 02 21, is done instead. A warranty of 15 years or 150,000 miles. |
| SI B12 04 20 (10172489) | 2020 X1, X2, 228i, and M235i, and the 2019 X2 M35i, built up to November 9, 2019 | P0638, P2112 | The throttle freezes at 23 degrees Fahrenheit or colder. The bulletin names only the B46D and B48E, so the older X1 and X2 stay out. |
| SI B12 10 17 (10149230) | B46 cars built through June 30, 2017 | P0507 | A high warm idle above 5,000 feet, fixed by software |
| SI B11 12 19 (10171479) | 2019 and 2020 cars with the July 2019 software or later | P0315 | A check for the crankshaft sensor wheel that was too strict |
| SI B12 10 21, Rev 2 of November 2022 (10228426) | 330e 2021-2022, 530e 2019-2022, X3 xDrive30e 2020-2022 | P0300 to P0304 | Rev 2: software can misjudge the mixture as too rich, which risks misfires, fixed by a free service action. The cylinder 1 code, 140110, comes from [Rev 1](https://static.nhtsa.gov/odi/tsbs/2022/MC-10212786-9999.pdf). |
| SI B12 11 25 (11025668) | 540i from 2024 and 740i from 2023 | P0171, P0172 | Mixture and uneven combustion faults from a software error, fixed in 2025 |
| SI B12 23 19 (10163995) | B46, N20, N26, and N55 cars built through February 2019 | P0335, P0336, P0420 | A lost crankshaft signal can damage the catalytic converter. Recall [18V-465](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=18V465000) replaces the sensor for free on cars built in May or June 2018. |
| SI B12 21 17 (10176362) | X1 and X2 with the B46 | P050B | A rough run and a stall right after a cold start, fixed by software |
| SI B11 18 16 (10146810) | X1 2016-2017 | P0597 to P0599 | Damaged wiring at the electric thermostat, with coolant in the harness. Corrosion means a new engine. |
| SI B17 01 21 (10214256) | 2, 3, and 4 Series with the four, built April 4, 2015 to October 1, 2018 | P0217 | The coolant vent line breaks at the cylinder head. A free service action. |
| SI B01 05 25 (11018561) | 530i and 740e 2017-2019, 530e 2018-2020 | P0217 | The expansion tank breathing line cracks. A warranty of 10 years or 120,000 miles. |
| SI B11 10 25 (11026946) | Newer four-cylinder 3, 4, and 5 Series, X3, X4, and Z4 | P0217 | Coolant leaks at the oil filter housing on the B46D and B48P. BMW fits new seals and a redesigned insert. |
| [SI B11 05 21](https://static.nhtsa.gov/odi/tsbs/2024/MC-11012077-0001.pdf), Rev 4 of December 2024 | 2021 M340i, M440i, 540i, X5, X6, and X7, built from September 2020 to May 24, 2021 | P0217, P0562 | The pulley on the coolant pump can fracture, and the belt comes off the pump and the alternator. A free service action. |
| [SI B11 01 19](https://static.nhtsa.gov/odi/tsbs/2019/MC-10163027-9999.pdf), May 2019 | B46, B48, and B58 cars from 2016 to 2019, without the 2019 330i, which has the newer body | P0562 | The rubber in the crankshaft's vibration damper tears. The signs, BMW's code 210601, the warnings for charging and heat, the pulley check, and a new damper with a new belt. |
| [SI B13 02 19](https://static.nhtsa.gov/odi/tsbs/2019/MC-10160250-9999.pdf) | X3 built from July 13, 2017 to May 5, 2018 | P0442, P0455 | The engine wiring can wear through the tank vent line. A spacer or a new line, as a free service action. |

The other PDFs are at `https://static.nhtsa.gov/odi/tsbs/<year>/MC-<NHTSA id>-9999.pdf`, and a few end in `-0001.pdf`.

Some inferences are weaker than others:

- **P0217.** The three coolant bulletins name a leak and no code. An engine that loses its coolant can overheat, which is P0217. P0128 means an engine that runs too cold, so it was removed.
- **The G60 and G70 bulletin.** It names "irregular combustion-related faults" and no misfire, so it carries no misfire code.
- **P0045, P0046, and P0299.** BMW describes a wastegate that is out of position or has an open circuit, and a loss of power. SI B01 02 25 and SI B01 07 21 give the symptoms and no code.
- **P0638 and P2112.** BMW's text says that the throttle sticks. The codes for a throttle that is out of range or stuck closed fit that best.
- **P0562.** SI B11 05 21 and SI B11 01 19 describe a belt that comes off or gets damaged, and SI B11 01 19 lists a "battery is not being charged" message. Neither names P0562.
- **P0442 and P0455.** SI B13 02 19 describes a hole worn in a vapor line and names no code, and the finding says so.
- **The coolant pump cars.** SI B11 05 21 names body codes, and its repair code names only the B58C and B58D. NHTSA's list for the same bulletin also has the 330i, 430i, and 530i. The finding covers the six-cylinder cars only.
- **The purge valve test.** BMW has the shop measure the valve. The test in Otto's finding, closing off the line at a warm idle and watching the short-term fuel trim, is a common shop test and is not from the bulletin.
- **The M35i models.** vPIC gives `X2` for the M35i and the 28i alike, so the finding says that it does not cover the other X2 models.
- **All-wheel drive.** vPIC gives the M340i the same name with and without xDrive, so the finding says "all-wheel-drive".

SI B12 23 19 names older engines too, so a 2016 328i or 335i gets that finding. It is the only entry in this file that they get.

## BMW's own codes

`BmwBSeriesBulletins.kt` holds 33 bulletins, and `BmwCodeTexts.kt` holds the meaning of each code. The table with every number is in [BMW fault memory](bmw-fault-memory.md#what-otto-hears). Eleven of the bulletins give no spoken finding, because no generic code fits them plainly or because the fault sets no light. Otto still knows their codes when the app reads the engine computer.

## Owner reports

`BmwBSeriesOwnerReports.kt` holds seven entries. Another one, on the crankcase vent diaphragm, was replaced on 2026-12-21 by BMW's own bulletin, SI B01 14 23, because the owner pages did not say that the repair can be free.

| Cars | Codes | Pattern | What the sources confirmed |
| --- | --- | --- | --- |
| B46 and B48, 2016-2019 | P0217 | Coolant leaks at the plastic oil filter housing | [One Bimmerpost thread](https://f30.bimmerpost.com/forums/showthread.php?p=31024481): a thread started by a 2018 330i owner, where one owner's housing cracked at about 52,000 miles and a 2018 430i owner's did too. Three Bimmerfest threads refused to load on 2026-12-21, so nothing rests on them. |
| B46 and B48 | P0300 to P0304 | Worn or sooty plugs, or a weak coil | [BMW's B46 training manual](https://archive.org/download/BMWTechnicalTrainingDocuments/ST1508%20F48%20Complete%20Vehicle/02_B46%20Engine.pdf) lists the causes of a weak spark and of sooty plugs, and says to swap the coil to prove it. [RPM Tuning](https://www.rpmtuning.pro/blogs/news/bmws-b48-the-common-problems), a shop that works on these engines, says that a tune wears plugs and coils sooner. [BimmerWorld](https://www.bimmerworld.com/Engine/Ignition/Ignition-Service-Package-B46A-F22-F3X-G30-F48-F39-G01-G02.html) gives BMW's interval of 60,000 miles for the first B46, and [SI B12 02 22](https://static.nhtsa.gov/odi/tsbs/2022/MC-10228424-9999.pdf) gives 60,000 miles or 72 months for the 2023 X1. |
| B58 and Supra | P0217 | Coolant loss with a different leak on each car | [B58 Racing](https://www.b58racing.com/guides/b58-common-problems) and [Bimmerpost](https://f30.bimmerpost.com/forums/showthread.php?p=32736751) |
| B58 and Supra | P0300 to P0306 | Worn plugs or a weak coil, sooner on a tuned car | [B58 Racing](https://www.b58racing.com/guides/b58-spark-plugs-and-coils) and [Bimmerpost](https://f30.bimmerpost.com/forums/showthread.php?p=30830148) |
| B58 and Supra | P0299 | The plastic charge pipe and its joints, mostly on tuned cars | [B58 Racing](https://www.b58racing.com/guides/b58-charge-pipe-install) and its [common problems page](https://www.b58racing.com/guides/b58-common-problems) for the hiss and the loss of power. It gives both sides on how often a stock pipe fails, and puts the risk mostly on tuned cars, so the finding says that a stock pipe seldom does. |
| B58 and Supra, tuned | P0014, P0015 | The exhaust cam falls off its target at high rpm | [Supra owners' thread on 130716](https://www.supramkv.com/threads/error-code-130716-vanos-exhaust-control-error-camshaft-is-stuck.17380/post-396674) |
| B58 and Supra, tuned | P0087 | The factory high-pressure pump runs out, sooner on ethanol | [B58 Racing](https://www.b58racing.com/guides/b58-fueling-guide) |

B58 Racing and BimmerWorld sell parts for these cars. Their pages name their sources or describe the part, and none of the findings sends the user to a shop's product.

## Repair guides

`BmwBSeriesRepairGuides.kt` holds six guides for engine jobs. `BmwBSeriesCheckGuides.kt` holds six checks for problems that set no warning light or no plain code.

| Id | Cars | Source | What the source confirmed |
| --- | --- | --- | --- |
| `b58-spark-plugs-coils` | M240i 2017-2021, 340i 2016-2018, 440i 2017-2020, 540i and 740i 2017-2019 | [Justin Buice](https://www.justinbuice.com/blog/2022/8/22/how-to-replace-you-bmw-f30-battery-gjy2p) | The covers and the brace, the socket sizes, the plug and coil numbers, the 0.030 inch gap, 23 newton meters for the plugs, and 8 for the coil bolts. BMW's own [torque table for the N54](https://workshop-manuals.com/bmw/3_series_e90/335i_n54_sal/4_tightening_torques/12__engine_electrical_system_(n54)/12__ignition_wires_spark_plugs/1_azd__spark_plugs/) gives 23, give or take 3, for every ungreased 12 millimeter plug, which is the size this engine takes. No BMW page for the B58 itself was read, and B58 Racing quotes NGK's general chart, 15 to 20. The page's address names a battery, but the page covers this job. [B58 Racing](https://www.b58racing.com/guides/b58-spark-plugs-and-coils) adds the step that cleans the plug wells. BMW's [table for the older 3 Series](https://workshop-manuals.com/bmw/3_series_e90/318d_n47_sal/4_tightening_torques/51__body_equipment_(sal)/71__gaskets-seals_loose_body_components/1_azd__seals_and_loose_body_parts/) replaces the brace bolts and turns the new ones by an angle, so the guide has the owner look both up. |
| `b58-oil-filter-change` | B58 cars to 2024, without the X5, X6, X7, and 840i, the 2023 and later 740i, and the 2024 and later 540i | [B58 Racing](https://www.b58racing.com/guides/b58-oil-change) | The two-turns method for the filter, which matches [BMW's SI B11 03 21](https://static.nhtsa.gov/odi/tsbs/2021/MC-10198899-9999.pdf), the 32 millimeter cap, the capacities, and 25 newton meters on the first cars only |
| `b48-oil-filter-change` | 330i 2019-2024 and 430i 2021-2024 | [Iconic Garage](https://www.iconic-garage.com/blogs/bmw-diy/bmw-g20-330i-oil-change-b46-b48-capacity-steps) | The steps, 5.25 liters, the filter number, the cap torque with the half turn back, and the thinner oil from 2025 on |
| `b58-turbo-clamp-oil-leak` | M240i, 340i, 440i, 540i, and 740i 2016-2018, built up to September 2017 | [BMW SI B11 15 16](https://static.nhtsa.gov/odi/tsbs/2019/MC-10153738-9999.pdf) | The loose band clamp, the order of the checks, 8.5 newton meters, and the 0.5 millimeter gap |
| `b58-charge-pipe` | M240i 2017-2021, 340i 2016-2019, 440i 2017-2020 | [B58 Racing](https://www.b58racing.com/guides/b58-charge-pipe-install) | The steps, the three-bolt flange, the time, the plugs for spare ports, the second check after a week, and the causes of a leak after the job. It gives no torque. |
| `b48-spark-plugs-coils` | 230i 2017-2021, 330i 2017-2018, 430i 2017-2020, 530i 2017-2019, X1 2016-2019, X2 and X3 2018-2019, X4 2019 | [BMW's B46 training manual](https://archive.org/download/BMWTechnicalTrainingDocuments/ST1508%20F48%20Complete%20Vehicle/02_B46%20Engine.pdf) | The coil checks, the slight turn as a coil comes out, the swap test, the causes of soot, and that a coil must not run without its plug. The cars, the 60,000 miles, and the 14 millimeter 12-point socket come from [BimmerWorld](https://www.bimmerworld.com/Engine/Ignition/Ignition-Service-Package-B46A-F22-F3X-G30-F48-F39-G01-G02.html). The preset gap and 23 newton meters, give or take 3, for plug 12120040551 come from [UroTuning](https://www.urotuning.com/products/spark-plug-set-of-6-bmw-b46-b48-b58-mini-all-f54-f55-f56-f57-f60-12120040551-ber-kt6). No page gave the coil bolt torque or said what covers the coils on each body, so the steps send the owner to the factory values. |
| `bseries-engine-link-creak` | X1 2016-2022, X2 2018-2022, 228i and M235i Gran Coupe 2020-2022 | [BMW SI B22 02 22](https://static.nhtsa.gov/odi/tsbs/2022/MC-10228427-9999.pdf) | What wear is normal: a 2 millimeter gap at the engine end, and cracks up to 10 millimeters at the subframe end. [SI B22 03 22](https://static.nhtsa.gov/odi/tsbs/2022/MC-10228428-9999.pdf) gives the noise, the cause, and index 02 or higher for the new link. |
| `bseries-wet-passenger-footwell` | X1 2016-2021, X2 2018-2021, 228i and M235i Gran Coupe 2020-2021 | [BMW SI B64 04 16](https://static.nhtsa.gov/odi/tsbs/2022/MC-10212525-9999.pdf), Rev 3 of February 2022 | The blocked or badly fitted drain hose, the part numbers, and the heater run. The words say "cutting", and the pictures show a slit about 30 millimeters long, not a shorter hose. Rev 3 adds that the heat shield and the exhaust come loose to reach the hose, so the guide leaves that part to a shop. [SI B64 05 20](https://static.nhtsa.gov/odi/tsbs/2020/MC-10182622-9999.pdf) gives the loose intake cover next to the cabin filter, on cars built up to October 20, 2020. |
| `bseries-no-start-below-freezing` | 230i, 330i, 430i, 530i, M240i, 340i, 440i, 540i, 740i, 740Li, X3, X4, and Z4 to 2019 | [BMW SI B12 03 19](https://static.nhtsa.gov/odi/tsbs/2019/MC-10170572-9999.pdf) | Ice on the starter's contacts, the message, the three codes, the revised starters, and the build date limit of February 2019. Recall [25V-636](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=25V636000) covers the 2019 330i and Z4, and tells owners to park outside. |
| `bseries-xdrive-shudder-tires` | 330i xDrive 2019-2020, the 530i, 540i, 740i, 740Li, and 840i with xDrive to 2020, and the M340i and X3 to X7 to 2020 | [BMW SI B27 02 20](https://static.nhtsa.gov/odi/tsbs/2020/MC-10176367-9999.pdf) | The tire checks that come first, the ban on unplugging the transfer case, the oil change with a calibration, and the 125 miles. BMW gives no tread limit, so the guide gives none. |
| `bseries-false-low-coolant-message` | X3, X4, X5, X6, and X7 to 2022, built up to August 2022 | [BMW SI B17 01 22](https://static.nhtsa.gov/odi/tsbs/2024/MC-10249425-0001.pdf), Rev 1 | The corroded pins on the level sensor, the mirror, and the new tank with a wiring repair kit |
| `bseries-battery-goes-flat` | X3 and X4 2021, 330i, M340i, 740i, 740Li, and X7 2021-2022, 230i and M240i 2022, 430i, M440i, 530i, 540i, X5, and X6 2021-2023 | [BMW SI B24 02 23](https://static.nhtsa.gov/odi/tsbs/2023/MC-10239603-9999.pdf) | Emissions recall 23E-A01, for a transmission computer that does not go to sleep. [SI B61 01 23](https://static.nhtsa.gov/odi/tsbs/2023/MC-10238083-9999.pdf), Rev 3, covers more cars with the same fault, gives code 80402F, and says not to register a new battery before the cause is found. It covers only cars with the energy recovery option, 1CE. The recall starts with 2021 cars, and [BimmerWorld](https://www.bimmerworld.com/BMW-B46TU-B58TU-Differences/) dates the 48-volt system on these sixes from 2021, so the guide starts at 2021. [SI B61 01 21](https://static.nhtsa.gov/odi/tsbs/2022/MC-10212793-9999.pdf) says that the 48-volt battery charges only with the hood open. [SI B61 03 21](https://static.nhtsa.gov/odi/tsbs/2024/MC-10250893-0001.pdf) is emissions recall 21E-A01, for the software of the 12-volt battery system, with a red message. |

NHTSA's recall lookup does not list emissions recalls, so the battery guide names both of them.

The sources for the B58 oil change, the plugs on the four, the six checks, and the turbo clamp give no job time, so those guides say that no time is given. Iconic Garage writes its steps for 2019 to 2022. It says that the filter is the same from 2023, so the guide keeps 2023 and 2024.

## Leaks

The [fluid leak table](fluid-leaks.md#the-spots) has five new rows for these cars from BMW's bulletins, added on 2026-12-22. The B46 and B48 have [a leak map](vacuum-leak-spots.md#bmw-b46-and-b48-20-liter-inline-4-turbo) with three spots since the same day.

## Candidates that were dropped

Owner reports and guides:

- **A cracked charge pipe on the B46 and B48, P0299.** Two shops, [RPM Tuning](https://www.rpmtuning.pro/blogs/news/bmws-b48-the-common-problems) and [Motronix](https://motronix.net/blog/bmw-charge-pipe-failure-n20-b48-n55-b58/), say that the plastic one cracks, RPM Tuning mostly on tuned cars. No owner's report was found and no BMW bulletin names it, so it is a spot on the leak map and not a finding for P0299.
- **P0128 from a failed thermostat.** Only product pages and pages written for every car name it.
- **VANOS solenoids on the B58.** BMW Tuning's own pages disagree on whether they fail often.
- **The high-pressure fuel pump on a stock B58.** One unconfirmed forum thread.
- **Oxygen and NOx sensors.** No source.
- **FCP Euro's blog.** The site refused to load, so no entry uses it.
- **Oil filter housing guide.** The B58 job takes the intake manifold and the engine computer tray out, and the engine's oil system needs priming before the first start. That is too much for twelve spoken steps. The B48 threads do not give enough steps.
- **Crankcase vent diaphragm guide and air filter guide.** The pages had too few steps.

BMW bulletins:

- **Service actions with a short VIN list or a software campaign.** 10145293, 10160333, and 10161545.
- **Older or other engines.** 10146567 and 10150901 are thermostat service actions for cars built before the B46, 10172490 covers the N20 and N55, 10169457 a V8, and 10230717 a diesel. 11010768, 10215742, and 10233154 cover the N63 V8.
- **No cause a driver could use, or no plain generic code.** 10146813, 10163998, 10160332, 10175269, 10171485, 10171484, and 10212780.
- **A starter noise on plug-in hybrids built to March 2018.** 10149573 names 21A511, which has no plain generic code.
- **Other air flap warranties.** 10224186, 10160236, and 10178998. SI B51 12 19 covers the codes, and [SI B01 03 25](https://static.nhtsa.gov/odi/tsbs/2026/MC-11030060-0001.pdf) the warranty of the lower flap. [SI B01 08 25](https://static.nhtsa.gov/odi/tsbs/2025/MC-11018730-0001.pdf) has BMW pay to clear a blocked lower flap on the same cars.
- **A procedure with no code.** 10249015.
- **Good bulletins that wait for a later pass.** [SI B34 03 20](https://static.nhtsa.gov/odi/tsbs/2020/MC-10177623-9999.pdf) covers rear brake pads that wear out early on the 330i and Z4. [SI B11 07 19](https://static.nhtsa.gov/odi/tsbs/2019/MC-10165277-9999.pdf) covers a rattle in neutral from the oil pump. SI B18 01 18 (10136336) covers an exhaust flap that rattles on the first B58. SI B12 05 19 (10159117) covers a false oil level message.
- **Software faults that only a dealer can fix.** 10236218, 10142925, 10136719, and 10163031 cover a jolt, a stall, a shift to neutral, and a stall after start. No check at home tells them apart.

## Recalls that no entry names

Otto looks up a car's recalls at NHTSA by itself. An entry names a recall only when the recall is about the part in that entry. These free recalls cover cars on this page, and only the lookup tells the owner about them:

- **Starter that can overheat and catch fire.** [25V-636](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=25V636000), [26V-056](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=26V056000), [26V-438](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=26V438000), and [25V-644](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=25V644000). The first one tells owners to park outside.
- **48-volt battery or starter generator cable.** [25V-202](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=25V202000), [25V-109](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=25V109000), and [25V-643](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=25V643000). The starter belt bulletin names [20V-761](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=20V761000).
- **Brakes.** [21V-598](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=21V598000) and [26V-422](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=26V422000).
- **Engine.** [19V-732](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=19V732000) for balance shaft bearings, [22V-513](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=22V513000) for a fuel rail, and [23V-863](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=23V863000) for a cylinder head cover.
- **Fuel tank and driveshaft.** [20V-700](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=20V700000) and [26V-525](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=26V525000).

## Not checked yet

- BMW's code 210601, for the vibration damper, has no spoken meaning in `BmwCodeTexts.kt` yet.
- The plug torque and gap for the newer four, the B46D and B48D, were not found, so those cars get no plug guide.
- No real B46, B48, or B58 has given its codes to the app yet.
- BMW's bulletins cover US cars. A car sold elsewhere can have another engine version under the same name.
- The class action about these oil filter housings, filed in January 2026, is an allegation, so Otto does not mention it.
