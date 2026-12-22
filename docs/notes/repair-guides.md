# Repair guides

A repair guide tells Otto how to walk a user through one common do-it-yourself job on one family of cars, by voice, one step at a time. Kevin asked on 2026-12-20 for the common problems on popular BMW, Jeep, Ford, and Honda models and their DIY fixes, with the N52 belt, tensioner, and pulley job as his example. Written 2026-12-20.

Each guide is a `RepairGuide` in `shared/garage/.../guide/`, in files named for the make, and for BMW also for the car or engine. The 18 guides for older Hondas, the K20, the Miata, and the Swift Sport are listed in [their own source page](honda-mazda-suzuki-sources.md#repair-guides). A guide names the cars it fits as `CarMatch` values, the signs that point to the job, an honest difficulty, the time, the tools, the parts, 5 to 12 spoken steps, the cautions, and one source.

## Where guides show up

Kevin picked both ways on 2026-12-20. On a call, the `repair_guide` tool lists the guides that fit the user's car, then gives one guide, and Otto walks the user through it one step at a time. On the Car screen of both apps, a Repair guides row opens the list of guides that fit the car, and each guide opens a page with its signs, cautions, tools, parts, steps, and source. A guide fits only when the car's make, model, and year are known, and its engine size too when the guide names one.

## Rules for a guide

Guides follow Kevin's bar for owner-reported knowledge from 2026-12-17, the same bar as [playbook variants](playbook-variants.md#rules-for-an-owner-report).

- Link one public page that was opened and read, that covers this job on these cars, and that agrees with what Claude knows. A how-to from a parts seller, an enthusiast wiki or blog, a forum write-up, or a maker's service bulletin counts. A content farm that writes the same page for every car does not. A video alone does not, because it cannot be read.
- Write every field in our own words. Never paste text from the page. Forum posts belong to their writers.
- Give a torque value or a part number only when the linked page states it, or when the maker's own procedure or torque table states it and the notes link that page. Where the two differ, the maker wins. Otherwise the step says to use the factory torque.
- Write steps for a person in a driveway, spoken aloud. Keep each step short and concrete, in order, with no markdown.
- Put real safety in the cautions: a cool engine, jack stands and never a jack alone, the battery, a photo of the belt route, and the coolant bleed.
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
| `ecoboost-35-spark-plugs` | Ford F-150 2011-2016, 3.5 liter gasoline | [Ford-Trucks thread](https://www.ford-trucks.com/forums/1361086-2011-spark-plug-replacement.html) | Removing the coils, the connector to unplug on the driver side, the PCV valve to move on the passenger side, the Motorcraft SP-534 plug, and a 0.030 inch gap. It gives no torque values. |
| `f150-blend-door-actuator` | Ford F-150 2009-2014 | [1A Auto](https://www.1aauto.com/how-to-replace-blend-door-actuator-2009-2014-ford-f-150/video/61252) | The passenger side actuator on dual-zone trucks, every trim piece and screw size, the red connector lock, the warning not to overtighten the screws, and that the driver side actuator needs the dash out. The page's instruction tab holds a written transcript. |
| `f150-iwe-vacuum-leak` | Ford F-150 2015-2020 | [Ford-Trucks thread](https://www.ford-trucks.com/forums/1579989-iwe-solutions.html) | That vacuum holds the hubs unlocked, the test with a vacuum gauge one section at a time, the usual leak points, the updated check valve FL3Z-3A788-B, and unplugging the solenoid as a stopgap. |
| `crv-ac-compressor-clutch` | Honda CR-V 2007-2011 | [Honda bulletin 12-072, NHTSA 10129324](https://static.nhtsa.gov/odi/tsbs/2014/MC-10129324-9999.pdf) | The signs, the 0.35 to 0.65 millimeter gap, the coil resistance, the on-car procedure without opening the refrigerant lines, the center nut torque, the special tools, and the part numbers. |
| `k24-vtc-actuator` | Honda Accord 2008-2012 and CR-V 2007-2012, 2.4 liter | [Honda bulletin 09-010, NHTSA 10041669](https://static.nhtsa.gov/odi/tsbs/2012/SB-10041669-6712.pdf) | The two-second cold start rattle, the procedure, the stopper pin, the 113 newton meter actuator bolt with no impact gun, the valve clearances, and the three hour wait. Honda wrote it for technicians, so the guide is Hard. |
| `k24-spark-plugs` | Honda Accord 2008-2012, 2.4 liter | [Paul's Travel Pictures](https://www.paulstravelpictures.com/Honda-Accord-K24Z2-I4-Engine-Spark-Plugs-Replacement-Guide) | The cover and coil removal, the 10 millimeter and 5/8 inch sockets, the Denso and Honda part numbers, and the 0.044 inch gap. It gives no torque value and says to stop just past the crush washer. |
| `k24-valve-adjustment` | Honda Accord 2003-2007, 2.4 liter | [iFixit](https://www.ifixit.com/Guide/How+to+Adjust+Valves+2003+2004+2005+2006+2007+Honda+Accord/95598) | The intake clearance of 0.21 to 0.25 millimeters, the exhaust clearance of 0.28 to 0.32 millimeters, and the 180 degree crank turns between cylinders. Its locknut torques disagree with Honda's bulletin, so the guide leaves them out. |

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
- The F-150 IWE guide covers 2015-2020 trucks because its source does. The 2004-2014 trucks use the same vacuum hubs, but no source for them was read.
