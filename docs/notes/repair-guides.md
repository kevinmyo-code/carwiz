# Repair guides

A repair guide tells Otto how to walk a user through one common do-it-yourself job on one family of cars, by voice, one step at a time. Kevin asked on 2026-12-20 for the common problems on popular BMW, Jeep, Ford, and Honda models and their DIY fixes, with the N52 belt, tensioner, and pulley job as his example. Written 2026-12-20.

Each guide is a `RepairGuide` in `shared/garage/.../guide/`, in files named for the make, and for BMW also for the car or engine. The 18 guides for older Hondas, the K20, the Miata, and the Swift Sport are listed in [their own source page](honda-mazda-suzuki-sources.md#repair-guides). A guide names the cars it fits as `CarMatch` values, the signs that point to the job, an honest difficulty, the time, the tools, the parts, 5 to 12 spoken steps, the cautions, and one source.

## Where guides show up

Kevin picked both ways on 2026-12-20. On a call, the `repair_guide` tool lists the guides that fit the user's car, then gives one guide, and Otto walks the user through it one step at a time. On the Car screen of both apps, a Repair guides row opens the list of guides that fit the car, and each guide opens a page with its signs, cautions, tools, parts, steps, and source. A guide fits only when the car's make, model, and year are known, and its engine size too when the guide names one.

## Rules for a guide

Guides follow Kevin's bar for owner-reported knowledge from 2026-12-17, the same bar as [playbook variants](playbook-variants.md#rules-for-an-owner-report).

- Link one public page that was opened and read, that covers this job on these cars, and that agrees with what Claude knows. A how-to from a parts seller, an enthusiast wiki or blog, a forum write-up, or a maker's service bulletin counts. A content farm that writes the same page for every car does not. A video alone does not, because it cannot be read.
- Write every field in our own words. Never paste text from the page. Forum posts belong to their writers.
- Give a torque value or a part number only when a page that was read states it. Where the maker's own procedure or torque table differs from the linked page, the maker wins. If the page is not the guide's one source, list it under [facts from other pages](#facts-from-other-pages) or in the note for that make. Otherwise the step says to use the factory torque.
- Write steps for a person in a driveway, spoken aloud. Keep each step short and concrete, in order, with no markdown.
- Never drop a step that the maker's procedure has in order to stay under 12 steps. The VTC guide once left out the step that sets the cam timing that way. Go up to 15 steps instead.
- Put real safety in the cautions: a cool engine, jack stands and never a jack alone, the battery, a photo of the belt route, and the coolant bleed. A test fails when a guide lists a jack but has no jack stand caution.
- Mark the difficulty honestly. A job that needs a lift or tools beyond a good home kit is Hard, and its cautions say when to go to a shop.
- Match the cars narrowly. Add the engine size when the job is engine specific. Match only the cars that the source covers.
- Drop a candidate that fails the bar, and record why below.

## The guides

| Id | Cars | Source | What the source confirmed |
| --- | --- | --- | --- |
| `n52-drive-belt` | `N52_CARS` | [e90post DIY thread](https://www.e90post.com/forums/showthread.php?p=11091236) | The steps, the T60 bit to swing the tensioner, the single-use aluminum tensioner bolt, and the BMW part numbers for the belt, tensioner, bolt, and idler. It gives no torque values. |
| `n52-valve-cover-gasket` | BMW 128i 2008-2013, 325i and 330i 2006, 328i and 328xi 2007-2013 | [FCP Euro](https://www.fcpeuro.com/blog/bmw-325i-valve-cover-gasket-replacement-n52) | The parts to remove, the 19 cover bolts, the single-use aluminum bolts and their part number, the gasket seating order, and the idle relearn. It gives no torque values. |
| `n52-oil-filter-housing-gasket` | `N52_CARS` | [FCP Euro](https://www.fcpeuro.com/blog/how-to-fix-a-leaky-oil-filter-housing-on-an-n51-n52-n54-or-n55-engine) | The leak signs, the risk of oil on the belt, the steps, the torques of 22, 25, and 16 newton meters, and the electric pump bleed. |
| `n52-water-pump-thermostat` | Same as the valve cover guide | [Bimmerpost thread](https://g42.bimmerpost.com/forums/showthread.php?p=27399875) | The removal order of the U hose, thermostat, and pump, the sway bar and wheel well access, the new bolts, the trapped coolant, the bleed with a charger, and job times of 3.5 to 8 hours. |
| `n52-spark-plugs-coils` | `N52_CARS` | [Bavmods](https://bavmods.com/pages/how-to-replace-spark-plugs-on-bmw-n52-engine-e9x-e8x-e6x-and-more-e-chassis-diy-guide) | The cowl removal, the coil release, the strut brace bolt for the fifth plug, oil in a plug well as a valve cover sign, and 18 foot pounds for the plugs. |
| `xj-crank-position-sensor` | Jeep Cherokee 1987-2001, 4.0 liter | [Cherokee Forum how-to](https://www.cherokeeforum.com/how-tos/a/jeep-cherokee-1984-2001-how-to-replace-crankshaft-position-sensor-398969) | Stalling as the sign, the sensor at the back of the engine reached from below, 11 or 13 millimeter bolts, the extension and universal joint, and the risk of a bolt dropping into the bell housing. |
| `xj-thermostat` | Jeep Cherokee 1987-2001, 4.0 liter | [Cherokee Forum how-to](https://www.cherokeeforum.com/how-tos/a/jeep-cherokee-1984-2001-how-to-replace-thermostat-399026) | The signs of a thermostat stuck open or shut, the steps, the spring side toward the engine, about 13 foot pounds on the housing bolts, and burping air over a few drives. |
| `pentastar-oil-filter-housing` | Jeep Wrangler 2012-2018 and Grand Cherokee 2011-2021, 3.6 liter | [8020 Automotive](https://8020automotive.com/chrysler-3-2-and-3-6-pentastar-oil-filter-housing-problem-guide/) | Why the plastic housing fails, the leak signs, the upper and lower intake removal with the fuel rails left on, the Dorman 926-959 and 926-876 housings, and the 2011-2013 bypass valve fitment trap. It gives no torque values. |
| `ecoboost-35-spark-plugs` | Ford F-150 2011-2016, 3.5 liter EcoBoost | [Ford-Trucks thread](https://www.ford-trucks.com/forums/1361086-2011-spark-plug-replacement.html) | Removing the coils, the connector to unplug on the driver side, the PCV valve to move on the passenger side, the Motorcraft SP-534 plug, and a 0.030 inch gap. It gives no torque values. |
| `f150-blend-door-actuator` | Ford F-150 2009-2014 | [1A Auto](https://www.1aauto.com/how-to-replace-blend-door-actuator-2009-2014-ford-f-150/video/61252) | The passenger side actuator on dual-zone trucks, every trim piece and screw size, the red connector lock, the warning not to overtighten the screws, and that the driver side actuator needs the dash out. The page's instruction tab holds a written transcript. |
| `f150-iwe-vacuum-leak` | Ford F-150 2015-2020 | [Ford TSB 20-2013, NHTSA 10170914](https://static.nhtsa.gov/odi/tsbs/2020/MC-10170914-0001.pdf) | The grinding in two wheel drive, the check valve FL3Z-3A788-B for 2015 to 2018, the hand pump test at 20 inches with no more than half an inch lost in a minute, and the software update for trucks built on or before September 17, 2018. It covers 2013 to 2018. |
| `crv-ac-compressor-clutch` | Honda CR-V 2007-2011 | [Honda bulletin 12-072, NHTSA 10129324](https://static.nhtsa.gov/odi/tsbs/2014/MC-10129324-9999.pdf) | The signs, the 0.35 to 0.65 millimeter gap, the coil resistance, the on-car procedure without opening the refrigerant lines, the center nut torque, the special tools, and the part numbers. |
| `k24-vtc-actuator` | Honda Accord 2008-2012 and CR-V 2007-2012, 2.4 liter | [Honda bulletin 09-010, version 5, NHTSA 10108045](https://static.nhtsa.gov/odi/tsbs/2017/SB-10108045-9340.pdf) | The two-second cold start rattle, the actuator 14310-R5A-305 that replaced 14310-R44-A01, the full procedure, the stopper pin, every torque, the valve clearances, and the three hour wait. Honda wrote it for technicians, so the guide is Hard. |
| `k24-spark-plugs` | Honda Accord 2008-2012, 2.4 liter | [Paul's Travel Pictures](https://www.paulstravelpictures.com/Honda-Accord-K24Z2-I4-Engine-Spark-Plugs-Replacement-Guide) | The cover and coil removal, the 10 millimeter and 5/8 inch sockets, the Denso and Honda part numbers, and the 0.044 inch gap. It gives no torque value and says to stop just past the crush washer. |
| `k24-valve-adjustment` | Honda Accord 2003-2007, 2.4 liter | [iFixit](https://www.ifixit.com/Guide/How+to+Adjust+Valves+2003+2004+2005+2006+2007+Honda+Accord/95598) | The intake clearance of 0.21 to 0.25 millimeters, the exhaust clearance of 0.28 to 0.32 millimeters, and the 180 degree crank turns between cylinders. Its locknut torques differ from Honda's bulletin 09-010, which is for the 2008 and later engines, so the guide takes them from Honda's own manual below. |

## Facts from other pages

A guide holds one source link. These facts came from other pages, which were read on 2026-12-21 in [the fact check](fact-check-2026-12-21.md).

| Guide | Fact | Page |
| --- | --- | --- |
| `n52-drive-belt` | Tensioner bolt at 25 newton meters plus 90 degrees, idler bolt at 40 | [BMW torque table](https://workshop-manuals.com/bmw/3_series_e91/325i_n52k_tour/4_tightening_torques/11__engine_(n52k)/28__v-ribbed_belt_w.tens.-deflect.elemt/1_azd__ribbed_v-belt_with_tension_and_deflection_system/) |
| `n52-drive-belt` | The Z4 belt, 11287628651, and the X5's own tensioner | [BMW Parts Deal](https://www.bmwpartsdeal.com/oem-2007-bmw-z4-drive_belt.html), [BimmerWorld](https://www.bimmerworld.com/Engine/Mechanical-Belt-Tensioner-BMW-11287565225.html) |
| `n52-valve-cover-gasket` | Plastic cover: 22 fasteners at 9 newton meters | [BMW N52K torque table](https://workshop-manuals.com/bmw/3_series_e92/328i_n52k_coupe/4_tightening_torques/11__engine_(n52k)/12__cylinder_head_with_cover/2_azd__cylinder_head_with_cylinder_head_cover/page_3196/) |
| `n52-valve-cover-gasket` | Metal cover: single-use aluminum bolts at 7 newton meters plus 90 degrees | [BMW N52 torque table](https://workshop-manuals.com/bmw/3_series_e90/330i_n52_sal/4_tightening_torques/11__engine_(n52)/12__cylinder_head_with_cover/2_azd__cylinder_head_with_cover/) |
| `n52-valve-cover-gasket` | The Valvetronic motor, the three bolts between the cams, and the order | [Z4 Forum write-up](https://z4-forum.com/threads/z4-specific-n52-valve-cover-gaskets-and-seals.139675/) |
| `n52-valve-cover-gasket` | The aluminum bolts fit the metal cover only | [BimmerWorld](https://www.bimmerworld.com/Engine/Gaskets/Valve-Cover-Bolt-Kit-Aluminum-11-12-0-409-288.html), [BMW training manual ST613](https://archive.org/download/BMWTechnicalTrainingDocuments/ST613%202007%20NG6%20Engines/03_2007%2520Engine%2520Mechanical.pdf) |
| `n52-oil-filter-housing-gasket` | No abrasive pads near open oil passages | [GM bulletin, NHTSA 10159569](https://static.nhtsa.gov/odi/tsbs/2017/MC-10159569-9999.pdf) |
| `n52-water-pump-thermostat` | Pump bolts at 10 newton meters plus 90 degrees | [BMW torque table](https://workshop-manuals.com/bmw/3_series_e91/325i_n52k_tour/4_tightening_torques/11__engine_(n52k)/51__water_pump_with_drive/1_azd__electric_water_pump_with_drive/) |
| `n52-spark-plugs-coils` | Plugs at 30 newton meters, or 22 foot pounds, with dry threads. The guide's own source says 18 foot pounds | [BMW torque table](https://workshop-manuals.com/bmw/3_series_e91/330i_n52k_tour/4_tightening_torques/12__engine_electrical_system_(n52k)/12__ignition_wires_spark_plugs/1_azd__spark_plugs/) |
| `xj-crank-position-sensor` | The original machined bolts, the flush fit, and 14 foot pounds | [1998 Cherokee manual](https://workshop-manuals.com/jeep/cherokee_4wd/l6-4.0l_vin_s/powertrain_management/computers_and_control_systems/crankshaft_position_sensor/component_information/locations/page_2004/) |
| `xj-thermostat` | The recess in the head, the bleed hole at the top, and 15 foot pounds. The page prints 16, and the 1988 and 1992 pages print 15 | [1998 Cherokee manual](https://workshop-manuals.com/jeep/cherokee_4wd/l6-4.0l_vin_s/engine_cooling_and_exhaust/cooling_system/thermostat_engine_cooling/component_information/specifications/page_1550/) |
| `xj-thermostat` | Ethylene glycol coolant, never propylene glycol | [1998 Cherokee manual](https://workshop-manuals.com/jeep/cherokee_4wd/l6-4.0l_vin_s/engine_cooling_and_exhaust/cooling_system/coolant/component_information/description_and_operation/description_and_operation/page_1376/) |
| `pentastar-oil-filter-housing` | The housings by year and the bolt order | [Dorman's instruction sheet](https://lordco.com/content/product_documents/BKKF/20240706/GF11611.pdf) |
| `pentastar-oil-filter-housing` | The seal kit 68191356, the 2014 exception, and 12 newton meters | [Chrysler, NHTSA 10190589](https://static.nhtsa.gov/odi/tsbs/2021/MC-10190589-9999.pdf) |
| `pentastar-oil-filter-housing` | The oil filter for each year | [Chrysler, NHTSA 10062953](https://static.nhtsa.gov/odi/tsbs/2013/SB-10062953-0335.pdf) |
| `pentastar-oil-filter-housing` | The coolant for each year, never mixed | [Chrysler, NHTSA 10216327](https://static.nhtsa.gov/odi/tsbs/2012/MC-10216327-9999.pdf) |
| `pentastar-oil-filter-housing` | Releasing fuel pressure with the battery still connected. The page is for Chrysler's 3.7 | [Durango manual](https://workshop-manuals.com/dodge/durango_2wd/v6-3.7l/powertrain_management/fuel_delivery_and_air_induction/fuel_pressure_release/system_information/service_and_repair/) |
| `ecoboost-35-spark-plugs` | Plugs at 11 foot pounds, which is 133 inch pounds. Both pages are secondary | [Ford Master X](https://fordmasterx.com/ford-3-5-ecoboost-torque-specs/), [F150 Forum](https://www.f150forum.com/f118/spark-plug-torque-478322/) |
| `ecoboost-35-spark-plugs` | The 2016 F-150 came with two 3.5 V6 engines. The app shows the guide only for the one with turbos, which [the VIN names](playbook-variants.md) | [Ford's 2016 product sheet](https://media.ford.com/content/dam/fordmedia/North%20America/US/product/2016/2016-f150-product-sheet.pdf) |
| `f150-iwe-vacuum-leak` | The noise pattern, the other leak points, and testing one section at a time | [Ford-Trucks thread](https://www.ford-trucks.com/forums/1579989-iwe-solutions.html) |
| `f150-iwe-vacuum-leak` | Unplugging the solenoid locks the hubs | [Ford, NHTSA 10181917](https://static.nhtsa.gov/odi/tsbs/2020/MC-10181917-0001.pdf) |
| `k24-spark-plugs` | 13 foot pounds and the 0.039 inch lower limit, from the 2005 Accord. The upper limit of 0.044 is the guide's own source | [2005 Accord manual](https://workshop-manuals.com/honda/accord/l4-2.4l/maintenance/tune-up_and_engine_performance_checks/spark_plug/component_information/specifications/) |
| `k24-spark-plugs` | Dry threads, no anti-seize | [NGK](https://ngksparkplugs.com/en/resources/5-things-you-should-know-about-spark-plugs), [Denso](https://www.densoautoparts.com/?p=246) |
| `k24-valve-adjustment` | Locknuts at 14 foot pounds intake and 10 exhaust, with oiled threads | [2005 Accord manual](https://workshop-manuals.com/honda/accord/l4-2.4l/engine_cooling_and_exhaust/engine/cylinder_head_assembly/valve_clearance/system_information/specifications/page_1923/) |
| `k24-valve-adjustment` | Tight valves are quiet and can burn, and Honda gaps tend to tighten | [Motor magazine, August 2007](https://www.motor.com/magazine-summary/tame-ticking-tappets-valve-adjustment-techniques-august-2007/) |

The 17 guides added on 2026-12-21 are in the BMW notes: 12 for the [E36 and E46](bmw-e36-e46.md#repair-guides) and 5 for the [B48 and B58](bmw-b48-b58.md#repair-guides).

The guides for the Mitsubishis, the older Jeep Cherokee jobs, and the Nissan 240SX are listed on their own pages: [Mitsubishi](mitsubishi-coverage.md#guides), [Jeep Cherokee XJ](jeep-xj-coverage.md#guides), and [Nissan S13](nissan-s13-coverage.md#guides).

## Candidates that were dropped

- **BMW E46 cooling system overhaul.** Back since 2026-12-21, from [BMW's own procedures](bmw-e36-e46.md#why-the-e46-cooling-guide-is-back). It was dropped first because the only full write-up found, the E46 Vault page, says to bleed at a screw on the thermostat housing. On the M54 E46 the bleed screw sits on top of the expansion tank, so the page does not agree with what Claude knows. A ZHP Mafia thread on the expansion tank alone had no bleeding steps.
- **Jeep XJ 4.0 water pump.** The one readable write-up, on Way A Life, has more than 40 steps, including the grille, the headlight bezels, the power steering pump, and the fan clutch. Twelve spoken steps would drop parts of the job, so the thermostat guide covers the common cooling job instead.
- **Honda Civic 2006-2011 engine mount.** The 1A Auto page for it has no readable steps, and no forum write-up was found that could be read.
- **Ford 3.5 EcoBoost spark plugs, other sources.** The Torque News and 1A Auto pages hold only video. The ford-trucks.com how-to covers the 4.6 and 5.4 engines, not the EcoBoost.
- **Pentastar oil filter housing, Fat Boys Offroad.** The page reads as a template written for search engines, with hedged torque values, so it was not used.

## Open questions

- The BMW file defines a private set for the 1 and 3 Series N52 cars, because the water pump and valve cover sources cover those cars only. If another file needs the same set, move it next to `N52_CARS`.
- The N52 sets follow `N52_CARS`, which lists 325i and 330i for 2006 only and has no 325xi or 330xi. If vPIC decodes the 2006 all wheel drive cars as `325xi` or `330xi`, both sets need those names.
- The F-150 IWE guide covers 2015-2020 trucks. Ford's bulletin covers 2013 to 2018, and the forum thread covers the later ones. The 2004-2014 trucks use the same vacuum hubs, but their parts differ.
- NHTSA's decoder does not say whether a 2015 or 2016 F-150 with a 3.5 V6 has turbos. Otto reads that from the VIN instead, so the EcoBoost plug guide shows on those trucks only when the VIN or the owner names the EcoBoost.
- The bleed steps for the sealed cooling system of the 1987 to 1990 Cherokee rest on forum posts only, so the thermostat guide sends those owners to look them up.
- Honda's versions of bulletin 09-010 disagree on the actuator for the 2010 and 2011 CR-V, so the guide sends those owners to a dealer for the number.
