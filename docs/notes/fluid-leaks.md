# Fluid leaks

Most fluid leaks set no trouble code, so a clean scan says nothing about them. Kevin asked on 2026-12-21 for a checkup that works without a code. The user calls and says that they smell burning oil or see a spot under the car. Otto asks what it looks like, where it is, and when it shows. Then he calls `check_fluid_leak`, tells the user where to look on that engine, asks for a photo, and offers the repair guide. There is no screen for it.

The spots, the check order, the warnings, and the guide come from tables in the app. The model only leads the conversation. [The architecture guide](../architecture.md#fluid-leaks-in-a-call) says how the parts connect.

Each spot is a `FluidLeak` in `shared/garage/.../leak/`, one file per make, and `FluidLeaks.kt` joins them. The warnings and the signs that tell the fluids apart are in `LeakingFluidWords.kt` in `shared/voice`. They are general car care, so they have no source rows.

## Rules for a row

A row follows [the rules for a repair guide](repair-guides.md#rules-for-a-guide), and these rules also hold.

- Link a page that says the part leaks on these cars and where the leak shows. A page that covers only the repair is not enough.
- Put the rows for one car in the order to check them. Put the spot that is easiest to see first when two are as likely.
- Write `look` as one or two short sentences that Otto can say aloud. Say where to look and what a leak looks like there.
- Name a guide only when it fixes this leak. The guide may cover fewer cars than the row, because the app offers it only when it fits the car.

## The spots

| Part | Fluid | Cars | Guide | Source | What the source confirmed |
| --- | --- | --- | --- | --- | --- |
| Valve cover gasket | Engine oil | `N52_CARS` | `n52-valve-cover-gasket` | [Bimmerpost thread on a 2010 328i xDrive](https://g42.bimmerpost.com/forums/showthread.php?p=22245892) | Oil from the valve cover runs onto the exhaust header and brings a burnt oil smell. [A second thread, on a 2006 330i](https://g42.bimmerpost.com/forums/showthread.php?p=30248662), reports the same drip onto the exhaust, with smoke. |
| Oil filter housing gasket | Engine oil | `N52_CARS` | `n52-oil-filter-housing-gasket` | [FCP Euro](https://www.fcpeuro.com/blog/how-to-fix-a-leaky-oil-filter-housing-on-an-n51-n52-n54-or-n55-engine) | Oil and dirt coat the front of the timing cover, the leak runs around the alternator, and a belt that slips off can go through the front crank seal. |
| Electric water pump and thermostat | Coolant | `N52_1_AND_3_SERIES` | `n52-water-pump-thermostat` | [Bimmerpost thread](https://g42.bimmerpost.com/forums/showthread.php?p=30793747) | On a 2011 328xi, coolant dripped from the bottom of the thermostat onto the splash shield. A 2006 330xi in the thread had coolant around the water pump and thermostat. |
| Valve cover gasket | Engine oil | BMW E36 sixes and M3 | `e36-valve-cover-gasket` | [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/E36-valve-cover/E36-Valve-Cover.htm) | One of the more common BMW oil leaks. Oil gets into the spark plug wells, and smells burnt when it reaches the exhaust. |
| Valve cover gasket | Engine oil | BMW E46 with the M54, and the E46 M3 | `e46-valve-cover-gasket`, `s54-valve-cover-gasket` | [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/16-ENGINE-Tackling_Your_Valve_Cover/16-ENGINE-Tackling_Your_Valve_Cover.htm), [FCP Euro](https://www.fcpeuro.com/blog/how-to-replace-s54-valve-cover-gaskets) | Read for the repair guides. |
| Oil filter housing gasket | Engine oil | BMW E46 sixes | `e46-oil-filter-housing-gasket` | [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/11-ENGINE-Oil_Filter_Housing_Gasket_Replacement/11-ENGINE-Oil_Filter_Housing_Gasket_Replacement.htm) | Oil runs down the left side of the engine and looks like an oil pan leak. |
| Expansion tank | Coolant | BMW E46 sixes | `e46-cooling-overhaul` | [E46 Vault](https://catatwo.github.io/e46vault/problems/expansion-tank) | Hairline cracks from heat, often on the seams or near the cap, with white residue. The page covers the M54, so the older M52TU cars rest on the same tank design, which is Claude's knowledge. |
| Oil filter housing | Coolant | BMW B46 and B48: 330i and 430i from 2017, and 530i, X3, X4, and Z4 from 2020 | none | [BMW SI B11 10 25](https://static.nhtsa.gov/odi/tsbs/2026/MC-11026946-0001.pdf) | The insert in the housing cracks and leaks coolant. The bulletin names body codes, not years, so the 2020 start is Claude's reading. [An owner thread](https://f30.bimmerpost.com/forums/showthread.php?p=31024481) has a 2018 330i and a 2018 430i whose housings cracked. |
| Turbo band clamp | Engine oil | BMW B58, 2016-2018 | `b58-turbo-clamp-oil-leak` | [BMW SI B11 15 16](https://static.nhtsa.gov/odi/tsbs/2019/MC-10153738-9999.pdf) | Oil at the bottom of the turbo near a loose band clamp, on engines built up to September 2017. |
| Oil filter housing | Engine oil and coolant | The first BMW B58 cars | none | [The Autopian](https://theautopian.com/how-a-plastic-part-on-bmws-b58-engine-can-turn-an-oil-change-into-a-3000-repair) | The plastic housing gets brittle, cracks, and leaks oil, coolant, or both. |
| Turbo coolant line fittings | Coolant | Ford F-150 2015-2016, 3.5 liter | none | [Ford-Trucks thread](https://www.ford-trucks.com/forums/1773485-2016-f-150-3-5-ecoboost-turbo-coolant-leak.html) | A 2016 truck leaked at the engine-side fitting of the passenger turbo's coolant line. [A 2015 owner](https://www.f150forum.com/f12/getting-ready-fix-turbo-line-coolant-leak-437294/) had the same, with coolant on the ground under that turbo. |
| Oil pan seal | Engine oil | Ford F-150 2017-2018, 3.5 liter | none | [Ford TSB 20-2051](https://static.nhtsa.gov/odi/tsbs/2020/MC-10171915-0001.pdf) | The pan's sealant does not stick well on trucks built up to 26 February 2018. |
| VTEC solenoid gaskets | Engine oil | The cars of the guide | `honda-vtec-solenoid-gasket` | [Motor magazine](https://www.motor.com/magazine/pdfs/082010_04.pdf) | Read for the repair guide. It was not read again for this row. |
| Front crankshaft seal | Engine oil | Honda Accord 2003-2012 and CR-V 2002-2012, 2.4 liter | none | [8020 Automotive](https://8020automotive.com/the-3-most-common-honda-k24-engine-problems/) | The seal wears with age and is the common K24 oil leak. The page names the Accord and CR-V but gives no years. |
| Valve cover gasket, oil pan gasket | Engine oil | Jeep Cherokee 1991-2001, 4.0 liter | `xj-find-oil-leak` | [Jeep's own leak check](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Testing%20and%20Inspection/Component%20Tests%20and%20General%20Diagnostics/Diagnosis%20and%20Testing%20Procedures/Checking%20For%20Oil%20Leaks/) | Read for the repair guide. It gives the order, from the top of the engine down. |
| Oil filter adapter seals | Engine oil | Jeep Cherokee 1987-1996, 4.0 liter | `xj-oil-filter-adapter` | [Cherokee Forum how-to](https://www.cherokeeforum.com/how-tos/a/jeep-cherokee-1984-1996-how-to-repair-oil-filter-adapter-leak-399063) | Read for the repair guide. |
| Oil filter housing | Engine oil | Jeep 3.6 liter, the cars of the guide | `pentastar-oil-filter-housing` | [8020 Automotive](https://8020automotive.com/chrysler-3-2-and-3-6-pentastar-oil-filter-housing-problem-guide/) | Read for the repair guide. |
| Valve cover gasket, front cam and crankshaft seals | Engine oil | Mazda Miata 1990-2005 | none | [Mazda Motorsports](https://www.mazdamotorsports.com/2020/04/02/miata-engine-oil-leaks-guide/) | The spots, their years, and that the front seals sit under the timing belt covers. |
| Cam angle sensor O-ring | Engine oil | Mazda Miata 1990-1997 | `miata-cam-angle-sensor-o-ring` | [Miata.net](https://www.miata.net/garage/cas_oring.html) | Read for the repair guide. Mazda Motorsports calls this leak very common. |
| Radiator top tank | Coolant | Mazda Miata 1990-2005 | none | [Miata.net buyer's guide](https://www.miata.net/garage/Checking%20Out%20a%20Used%20Miata%20-%20Update%202018.pdf) | The plastic turns from black to brown as it ages, and brown tops crack or burst. |
| Valve cover gasket | Engine oil | Mitsubishi Lancer 2008-2017, Outlander 2.4 2008-2013, Outlander Sport 2011-2021 | none | [Mitsubishi TIN-21-13-001](https://static.nhtsa.gov/odi/tsbs/2021/MC-10191961-0001.pdf) | Mitsubishi asks dealers for photos of leaks at this gasket on these cars. It leaves out turbo cars. |
| Rocker cover seal | Engine oil | Mitsubishi Outlander 2014-2016, 2.4 liter | none | [Mitsubishi TSB-16-11-001](https://static.nhtsa.gov/odi/tsbs/2016/SB-10091428-0335.pdf) | Too little sealant was applied at the factory. |
| Front crankshaft oil seal | Engine oil | Mitsubishi Lancer, Ralliart, Evolution X, and Outlander 2.4, 2008-2011 | none | [Mitsubishi TSB-16-11-003](https://static.nhtsa.gov/odi/tsbs/2016/SB-10091466-0335.pdf) | Sand damages the lip of the seal behind the crankshaft pulley. |
| Transmission water hose | Coolant | Mitsubishi Outlander 2016-2020, 2.4 liter | `outlander-cvt-water-hose` | [Mitsubishi bulletin](https://static.nhtsa.gov/odi/tsbs/2020/MC-10179518-0001.pdf) | Read for the repair guide. |
| Valve cover gasket | Engine oil | Nissan 240SX with the KA24DE | none | [8020 Automotive](https://8020automotive.com/nissan-ka24de-engine-guide/) | The gasket fails with age, and oil drips down the block or gets into the spark plug tubes. |
| Front crankshaft seal | Engine oil | Nissan 240SX with the KA24E or KA24DE | none | [NICOclub thread](https://forums.nicoclub.com/common-oil-leaks-t122319.html) | The most named spot in the thread. The pulley throws oil onto the alternator and the crossmember. |

The valve cover row covers every N52 car, but its sources are 3 Series cars. The gasket and the exhaust side are the same on the other N52 cars. That is Claude's knowledge, not a source.

## Cars with no checked spots

Otto uses his general knowledge for these cars, and he says so.

- **Honda K20, FD2R, and Civic Si.** Two forum threads name the VTEC solenoid gasket and the oil pressure sender, but no owner confirmed the cause.
- **Nissan S13 with the SR20.** The threads found do not say which SR20 they are about, or they are about the transmission.
- **Suzuki Swift Sport, and the CK and CM Lancer.** No page was found that says what leaks on them.
