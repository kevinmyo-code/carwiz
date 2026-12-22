# Vacuum leak spots

Sourced data for the vacuum leak card. The card shows a top-down engine sketch with numbered spots. Each spot names one zone from this fixed list: AirIntakeBoot, ThrottleBody, IntakeManifoldGasket, CrankcaseVent, ValveCoverVent, BrakeBoosterHose, EvapPurgeLine, SmallVacuumHoses, IntakeRunnerValve, OilFillerCap, ChargePipe, Intercooler. How each engine sits in the car, and which engines are drawn as a typical one, is in [the cylinder numbering note](cylinder-numbering.md).

The pages were fetched on 2026-12-20 and 2026-12-21. A spot is listed only when a fetched page names it for that engine. A location is given only when a page states it. Most pages do not rank their spots. Where a page ranks one, the table says so. Otherwise the order is a judgment from how strongly and how often the sources name the spot.

Model years outside the sources come from the brief and are marked "brief". OBD-II years only.

Tests that need a scan tool use live data Otto already reads: short-term fuel trim (STFT) and boost.

## Rules for the checks

The fact-check of 2026-12-21 set these rules. The wording lives once, in `LeakChecks.kt`.

- **No check sprays a cleaner at a running engine.** The label on [CRC carburetor cleaner](https://www.crcindustries.com/media/ledn/label_es-1003900.pdf) says it is extremely flammable, may cause flash fires and engine backfires, and must not go on hot surfaces or a hot engine. The [non-chlorinated CRC brake cleaner sheet](https://gacc.nifc.gov/gbcc/dispatch/id-eic/admin/SDS%20PDFs/Brakleen%20Brake%20Parts%20Cleaner%20Non%20Chlorinated_CRC_SDS_1.13.16.pdf) says to keep it off hot surfaces and energized equipment. The [chlorinated one](https://www.easternct.edu/environmental-health-and-safety/_documents/Brakleen_parts_cleaner_aerosol_05089_CRC.pdf) can break down into phosgene.
- **The spray check uses water.** "Mist water" below means this: with the engine cold, start it and mist water from a spray bottle on the joint. An idle change marks the leak. Chrysler gives the same check for the 3.6 V6, with the same fan and belt warning, in its [2011 Chrysler 200 service information](https://manuals.autorepairshq.com/Chrysler/2011/200%20V6-3.6L/) and its [2012 Wrangler manual](https://charm.li/Jeep/2012/Wrangler%20V6-3.6L/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Intake%20Manifold/Testing%20and%20Inspection/).
- **A boost leak test has limits.** "Boost leak test" below means this: engine off, oil filler cap off, air fed in slowly, never past the tester maker's limit, and nobody near the couplers. The Turner N55 page below asks for the open oil cap so the crankcase does not pressurize.

## Generic, any engine

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Intake manifold gasket. The source calls it "number one location on many engines." | IntakeManifoldGasket | Mist water. |
| 2 | PCV valve and its hose | CrankcaseVent | Look for a cracked or collapsed hose. Wiggle it at idle and listen for a hiss or an idle change. |
| 3 | Brake booster hose | BrakeBoosterHose | Look for cracks and a loose fit at both ends. Listen for a hiss that changes when you press the brake. |
| 4 | Cracked intake tube between the air filter box and the throttle body | AirIntakeBoot | Squeeze and bend the tube and look for cracks, mainly on the underside. |
| 5 | EVAP purge valve stuck open | EvapPurgeLine | Pinch the purge hose at idle. If STFT falls back toward zero, the valve leaks. |

Sources:

- https://carcodefinder.com/guides/how-to-check-for-vacuum-leak/ (the five spots, intake manifold gasket ranked first)
- https://jeepfixes.com/how-to-diagnose-a-jeep-vacuum-leak/ (hiss test, hose ends as common failure points)

## BMW M54, 2.5 and 3.0 liter inline 6

- Covers: E46 3 Series (2001 to 2006), Z3 and Z4, X3 and X5 of the period. Brief adds E39 and E60 5 Series and E83 X3.
- Layout: Inline6, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Crankcase vent (CCV) valve and its hoses. A failed one hisses from under the intake manifold. The lower oil return hose often perishes. | CrankcaseVent | At idle, listen for a hiss from under the intake manifold. |
| 2 | Intake boot between the airflow sensor and the throttle body | AirIntakeBoot | Look for cracks on the underside of the boot. |
| 3 | DISA intake valve O-ring | IntakeRunnerValve | Mist water. |
| 4 | Intake manifold gaskets, which shrink with age | IntakeManifoldGasket | Mist water. |
| 5 | Oil filler cap O-ring | OilFillerCap | Check the cap's rubber ring for cracks or flattening. |
| 6 | Brake booster check valve and hose | BrakeBoosterHose | Look for cracks in the hose. Listen for a hiss near the booster. |

Sources:

- https://www.zhpmafia.com/forums/archive/index.php/t-8303.html (owners of M54 cars name all six spots, and both intake boots)
- https://www.fcpeuro.com/blog/how-to-replace-a-bmw-330xi-pcv-system-m52tu-and-m54 (CCV hiss under the intake manifold, lower return hose)

## BMW N52, 3.0 liter inline 6

- Covers: 3 Series, 5 Series, X3, X5, Z4, and 1 Series. Brief gives E90 328i, E60 528i, E83 X3, E70 X5 3.0si, E85 Z4, 2006 to 2013.
- Layout: Inline6, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Crankcase vent (PCV) diaphragm, built into a plastic valve cover. An early car with a metal cover has a separate valve. | ValveCoverVent | At idle, ease the oil cap off. Light suction is normal. A cap that is hard to pull off points here. So does a whistle near the valve cover. |
| 2 | Intake boots | AirIntakeBoot | Squeeze the boots and look for cracks. |
| 3 | Oil cap seal | OilFillerCap | Check the cap's rubber seal for cracks or flattening. |
| 4 | Intake manifold gaskets | IntakeManifoldGasket | Smoke test along the manifold edge. The engine holds little vacuum at idle, so a spray test can miss a leak. |

The brake booster hose is not a spot. On this engine a vacuum pump feeds the booster, not the intake manifold. The DISA valve seals are not a spot either, because no source above the bar names them, and only the [330i manifold](https://www.bimmerworld.com/Intake-Fuel/Intake-Systems/E90-330i-N52-Intake-Manifold-BMW-11617559523.html) has the two valves.

Sources:

- https://g42.bimmerpost.com/forums/showthread.php?p=27157512 (an E90 owner's hunt: loose intake boot clamps, hard manifold gaskets, a cracked vent hose, the oil cap test)
- [MOTOR magazine, October 2010](https://www.motor.com/magazinepdfs/102010_02.pdf) (a cap that is hard to pull off points to the vent valve)
- [BMW training ST501, engine mechanical](https://archive.org/download/BMWTechnicalTrainingDocuments/ST501%20New%20Engine%20Technology/04_Engine%20Mechanical.pdf) (little vacuum in the intake manifold, a vacuum pump for the brake booster)
- [BMW training ST613, engine mechanical](https://archive.org/download/BMWTechnicalTrainingDocuments/ST613%202007%20NG6%20Engines/03_2007%2520Engine%2520Mechanical.pdf) (the vent valve built into the plastic cover of the N52KP and N51)
- [BMW SI B11 03 08](https://static.nhtsa.gov/odi/tsbs/2018/MC-10145282-9999.pdf) (a good valve keeps a slight vacuum in the crankcase)

## BMW N54 and N55, 3.0 liter inline 6 turbo

- Covers: N54 in the E90, E92, and E93 335i and 335is. N55 in the F30 and F34 335i and the F32 and F33 435i. Brief adds 135i, 535i, and X5 and X6 35i.
- Layout: Inline6, turbocharged. The N54 has two turbos, the N55 one.
- These are boost leaks, so most show up under load, not at idle.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Plastic charge pipe, which splits | ChargePipe | Look for cracks along the pipe. Boost leak test. |
| 2 | Intercooler connections and O-rings | Intercooler | Boost leak test. Listen for a hiss at the intercooler joints. |
| 3 | Diverter valves with a torn diaphragm | ChargePipe | Boost leak test. Listen for a hiss at each diverter valve. |
| 4 | PCV check valve in the valve cover | ValveCoverVent | Boost leak test. Air escaping inside the valve cover points here. |
| 5 | Charge pipe to throttle body joint, and the throttle body gasket | ThrottleBody | Boost leak test. Listen at the throttle body. |
| 6 | Small vacuum lines to the wastegates, and on the N54 also to the boost canisters and diverter valves | SmallVacuumHoses | Look for cracked lines. The source says cracks can be hard to spot. |

Boost leak test, per the Turner N55 page: cap the turbo inlet, take off the oil filler cap so the crankcase does not pressurize, and feed shop air up to 20 psi. A drop of 1 psi per second or slower means the system seals.

Sources:

- https://www.turnermotorsport.com/p-641167-n54-turbo-boost-leak-tester/ (N54 models, intercooler, diverter valves, intake manifold)
- https://www.turnermotorsport.com/p-60287176-turbo-boost-leak-testers-single-turbo-boost-leak-tester-n55-bmw-f30-f32-f33-f34/ (N55 models, split charge pipes, intercooler O-rings, diverter valve diaphragms, PCV check valve, throttle body gaskets, test pressure)
- https://www.torquecars.com/bmw/n55-problems.php (charge pipes split at the joints, intercooler connections as the weak spot)
- https://g42.bimmerpost.com/forums/showthread.php?p=16811900 (N54 cracked charge pipe, vacuum lines, charge pipe to throttle body joint)
- [BMW training ST501, N55 engine](https://archive.org/download/BMWTechnicalTrainingDocuments/ST501%20New%20Engine%20Technology/06_N55%20Engine.pdf) (the N55 diverter valve is electric, not pneumatic)

## BMW B58, 3.0 liter inline 6 turbo

- Covers: 340i, 440i, 540i, M340i, M440i, X3 M40i, X4 M40i, Z4 M40i, and Toyota GR Supra 3.0. Brief adds M240i and X5 40i, 2016 and later.
- Layout: Inline6, turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Charge pipe connections and clamps, from the turbo to the throttle body | ChargePipe | With the engine cold and off, pull on the pipe at the turbo. Look for a loose clamp, a crack, or oil residue. |
| 2 | Crankcase vent valve, a rubber diaphragm built into the valve cover | ValveCoverVent | Listen for a high whistle under the engine cover at idle. Blue or white smoke after a cold start points here too. |
| 3 | EVAP purge valve that has broken inside | EvapPurgeLine | Listen for loud clicking at the valve. With the engine warm and idling, close off its line to the engine. If STFT falls back toward zero, the valve leaks. |

Sources:

- [BMW SI B01 14 23](https://static.nhtsa.gov/odi/tsbs/2023/MC-10245365-0001.pdf) (spot 2: the split diaphragm, the whistle, the smoke, and the longer warranty)
- [BMW SI B13 04 20](https://static.nhtsa.gov/odi/tsbs/2020/MC-10176363-9999.pdf) (spot 3: the purge valve breaks inside and clicks)
- https://www.b58racing.com/guides/b58-common-problems (spots 1 and 2)

## BMW B46 and B48, 2.0 liter inline 4 turbo

- Covers: the cars in `B46_B48_CARS`, 2016 and later. RPM Tuning says that the two engines fail in the same places. BMW's manual for the X1 calls these parts hoses, so the spot does not say plastic.
- Layout: Inline4, turbocharged. The card shows a typical engine, because the engine sits lengthwise in some of these cars and crosswise in others.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Charge pipe and its couplers, from the turbo to the throttle body | ChargePipe | With the engine cold and off, look for a crack, a loose clamp, or an oily ring at each joint. A loud whoosh with a sudden loss of power points here, most of all on a tuned car. |
| 2 | Crankcase vent valve, built into the valve cover | ValveCoverVent | Look for oil around the oil filler cap, and a burnt oil smell after parking. Wipe the cap and its neck clean first. |
| 3 | EVAP purge valve that has broken inside | EvapPurgeLine | The same check as on the B58. |

The brake booster hose is not a spot, because a vacuum pump on the engine feeds the booster.

Sources:

- [RPM Tuning](https://www.rpmtuning.pro/blogs/news/bmws-b48-the-common-problems) (spots 1 and 2, from a shop that works on these engines and sells parts for them)
- [BMW SI B13 04 20](https://static.nhtsa.gov/odi/tsbs/2020/MC-10176363-9999.pdf) (spot 3)
- [BMW's B46 training manual](https://archive.org/download/BMWTechnicalTrainingDocuments/ST1508%20F48%20Complete%20Vehicle/02_B46%20Engine.pdf) (the vent valve in the valve cover, the charge air hoses, the vacuum pump, and the warning that oil left at the filler cap can mislead)
- [Motronix](https://motronix.net/blog/bmw-charge-pipe-failure-n20-b48-n55-b58/) (the oily ring at a leaking coupler, on the B48 too)

## Jeep 4.0 liter inline 6

- Covers: XJ Cherokee. Brief adds 1996 to 2001 XJ, 1997 to 2006 TJ Wrangler, and 1999 to 2004 WJ Grand Cherokee, which use the same 4.0 (inferred, no fetched page names them).
- Layout: Inline6, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Brake booster check valve and the large hose from the intake to the booster | BrakeBoosterHose | Pull the check valve and blow through it. Air should pass one way only. |
| 2 | Crankcase vent (CCV) elbow and line at the rear, where it runs to the intake manifold | CrankcaseVent | Look for a cracked elbow or hose. Wiggle it at idle and listen for a change. |
| 3 | Large bellows tube into the throttle body | AirIntakeBoot | Look for cracks and check it is seated fully. |
| 4 | Small vacuum hoses off the intake, mainly at their ends | SmallVacuumHoses | Look for cracks, dry rot, and hoses slipped off their fittings. |
| 5 | Intake manifold gasket, and a loose rear manifold bolt | IntakeManifoldGasket | Mist water. |
| 6 | Throttle body gasket, where it bolts to the intake manifold | ThrottleBody | Mist water. |

Sources:

- https://naxja.org/threads/beginners-guide-to-hunting-down-a-vacuum-leak-101-bad-idle.1093870/ (all six spots on the XJ, check valve blow test, rear manifold bolt)
- https://jeepfixes.com/how-to-diagnose-a-jeep-vacuum-leak/ (booster hose, PCV hose, hose ends)

## Jeep 3.6 Pentastar V6

- Covers: JK Wrangler (2012 to 2018) and JL Wrangler (2018 and later), WK2 Grand Cherokee (2011 and later, brief). The factory pages are for the 2012 Wrangler.
- Layout: V6, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Intake manifold gaskets | IntakeManifoldGasket | Mist water. |
| 2 | PCV valve or its hose, on the passenger side valve cover | CrankcaseVent | Listen for a whistle or hiss. Look for a cracked hose. |
| 3 | EVAP purge valve stuck open | EvapPurgeLine | Pinch the purge hose at idle. If STFT returns to normal, the valve leaks. |

The brake booster is not a spot. The [2011 to 2015](https://www.quadratec.com/products/crown-automotive-brake-booster-vacuum-pump-grand-cherokee-36l-engine) and [2016 to 2018](https://www.quadratec.com/products/crown-automotive-brake-booster-vacuum-pump-jeep-grand-cherokee-wk-36l-engine) Grand Cherokee 3.6 has a booster vacuum pump, so pinching the hose may prove nothing. The air intake tube is not a spot either. This engine has no airflow sensor, so air that enters before the throttle does not make it run lean.

Sources:

- Jeep's 2012 Wrangler manual, [intake manifold leak test](https://charm.li/Jeep/2012/Wrangler%20V6-3.6L/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Intake%20Manifold/Testing%20and%20Inspection/) (spot 1 and the water test)
- Jeep's 2012 Wrangler manual, [PCV valve](https://charm.li/Jeep/2012/Wrangler%20V6-3.6L/Repair%20and%20Diagnosis/Powertrain%20Management/Emission%20Control%20Systems/Positive%20Crankcase%20Ventilation/Positive%20Crankcase%20Ventilation%20Valve/Description%20and%20Operation/Positive%20Crankcase%20Ventilation%20%28PCV%29%20Valve%20-%20Operation/) (spot 2, on the right cylinder head cover)
- Jeep's 2012 Wrangler manual, [P0441 chart](https://charm.li/Jeep/2012/Wrangler%20V6-3.6L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0441/) (spot 3, tested for holding vacuum)

## Ford 3.5 EcoBoost V6

- Covers: F-150 (first generation 2011 to 2016, second generation 2017 and later) and Taurus 2010 to 2019. Brief adds Expedition and Explorer Sport.
- Layout: V6, twin turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Intercooler silicone boots, which join the hard charge pipes to the intercooler and intake manifold. The source calls them the most common leak point. | Intercooler | Boost leak test. Soapy water on a boot bubbles at a leak. With the pressure off, flex each boot and look for cracks. |
| 2 | Charge pipe joints: turbo to pipe, pipe to intercooler, intercooler to intake manifold | ChargePipe | Check each clamp is tight. Boost leak test, listening for a hiss at each joint. |
| 3 | Intercooler core, which a stone can puncture | Intercooler | Look for damaged fins. Boost leak test, listening for a hiss at the core. |
| 4 | Intake manifold gaskets | IntakeManifoldGasket | Smoke test, or listen for a hiss at idle around the manifold. |
| 5 | Vacuum hoses, or a stuck PCV valve | CrankcaseVent | Look for cracked or loose hoses. Listen for a hiss at idle. |
| 6 | Throttle body gasket | ThrottleBody | Listen for a hiss at the throttle body. |

Sources:

- https://apextechnation.com/articles/ford-f150-ecoboost-p0299-turbo-underboost (spots 1 to 3, boots ranked first among boost leaks, F-150 generations, boost leak test. The page flexes the boots under pressure, which Otto does not repeat.)
- Ford's 2012 manuals, adaptive fuel pages for the [F-150 3.5 Turbo](https://charm.li/Ford/2012/F%20150%202WD%20V6-3.5L%20Turbo/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Initial%20Inspection%20and%20Diagnostic%20Overview/Adaptive%20Fuel%20Diagnostic%20Trouble%20Code%20%28DTC%29%20Diagnostic%20Techniques/) and the [Taurus 3.5 Turbo](https://charm.li/Ford/2012/Taurus%20AWD%20V6-3.5L%20Turbo/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Initial%20Inspection%20and%20Diagnostic%20Overview/Adaptive%20Fuel%20Diagnostic%20Trouble%20Code%20%28DTC%29%20Diagnostic%20Techniques/) (spots 4 to 6. They also say that a vacuum leak adds fuel at idle but little at higher rpm.)

## Ford 5.0 Coyote V8

- Covers: Mustang GT (2011 and later) and F-150 (2011 and later, brief). The factory pages are for the 2012 Mustang and F-150.
- Layout: V8, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Intake manifold gaskets | IntakeManifoldGasket | Mist water. |
| 2 | PCV hose, or a stuck PCV valve | CrankcaseVent | Look for a cracked or loose hose between the valve cover and the intake manifold. Listen for a hiss there at idle. |
| 3 | Air intake tube between the airflow sensor and the throttle body | AirIntakeBoot | Look for cracks or a loose clamp. |
| 4 | Brake booster hose. An F-150 from 2021 has an electric booster, so it has no such hose. | BrakeBoosterHose | Listen for a hiss near the booster. Watch fuel trims while you press the brake. |

Sources:

- Ford's 2012 manuals, adaptive fuel pages for the [Mustang 5.0](https://charm.li/Ford/2012/Mustang%20V8-5.0L%20VIN%20F/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Initial%20Inspection%20and%20Diagnostic%20Overview/Adaptive%20Fuel%20Diagnostic%20Trouble%20Code%20%28DTC%29%20Diagnostic%20Techniques/) and the [F-150 5.0](https://charm.li/Ford/2012/F%20150%202WD%20V8-5.0L/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Initial%20Inspection%20and%20Diagnostic%20Overview/Adaptive%20Fuel%20Diagnostic%20Trouble%20Code%20%28DTC%29%20Diagnostic%20Techniques/) (all four spots)
- [Ford recall 21V-533](https://static.nhtsa.gov/odi/rcl/2021/RCLRPT-21V533-9119.PDF) (electronic brake boosters on the 2021 F-150)
- [Ford bulletin 10160866](https://static.nhtsa.gov/odi/tsbs/2019/MC-10160866-0001.pdf) (the PCV valve as its own part on the 2018 F-150)

## Ford 5.4 3V Triton V8

- Covers: F-150 (2004 to 2008 in the sources, 2004 to 2010 per the brief) and Expedition.
- Layout: V8, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | PCV hose rubber elbow, where it meets the intake manifold | CrankcaseVent | Feel the elbow for tears or dry rot. Listen for a hiss there. |
| 2 | Brake booster or its hose | BrakeBoosterHose | Check the hose is on. Watch fuel trims while you press the brake. A jump points to the booster. |
| 3 | Vacuum line that came loose or off | SmallVacuumHoses | Look for loose, cracked, or disconnected lines, also at the back of the engine. |
| 4 | Intake manifold gaskets | IntakeManifoldGasket | Mist water. |

Sources:

- https://troubleshootmyvehicle.com/ford/4.6L-5.4L/troubleshooting-p0171-and-p0174-page-3 (PCV elbow as the most common vacuum leak, cold engine for a spray test, F-150 and Expedition coverage)
- Ford's 2006 F-150 5.4 manual, [adaptive fuel page](https://charm.li/Ford/2006/F%20150%202WD%20Pickup%20V8-5.4L%20VIN%205/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Initial%20Inspection%20and%20Diagnostic%20Overview/Diagnostic%20Strategies/Adaptive%20Fuel%20DTC%20Diagnostic%20Techniques/) (spots 2 to 4)

## Honda K20 and K24, 2.0 and 2.4 liter inline 4

- Covers: CR-V, Accord 4 cylinder, Element, Civic Si, and TSX. The factory pages are for the 2008 CR-V and Civic Si. The brief adds the rest.
- Layout: Inline4, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Air intake hose between the air filter box and the throttle body | AirIntakeBoot | Bend the hose and look for cracks, mainly on the underside. |
| 2 | PCV valve or its hose | CrankcaseVent | Wiggle the hose at idle and listen for an idle change. Pinch the hose lightly at idle. A good valve clicks. |
| 3 | Intake manifold gasket | IntakeManifoldGasket | Mist water. |
| 4 | Brake booster or its vacuum line | BrakeBoosterHose | Pump the brake at idle and watch STFT. A big spike points here. |
| 5 | EVAP purge valve stuck open | EvapPurgeLine | Pinch the purge hose at idle. If STFT falls to zero, the valve leaks. |

Sources:

- Honda's P0171 charts for the [2008 CR-V](https://charm.li/Honda/2008/CR-V%202WD%20L4-2.4L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0171/DTC%20Troubleshooting/) and the [2008 Civic Si](https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0171/DTC%20Troubleshooting/) (all five spots)
- https://workshop-manuals.com/honda/accord/l4-2.4l/powertrain_management/emission_control_systems/positive_crankcase_ventilation/positive_crankcase_ventilation_valve/component_information/testing_and_inspection/ (Honda's own PCV check: the valve clicks when the hose is lightly pinched at idle)

## Honda R18, 1.8 liter inline 4

- Covers: Civic 2006 to 2015, not the Si. The factory page is for the 2008 Civic 1.8.
- Layout: Inline4, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Clean air intake hose, also called the intake boot | AirIntakeBoot | Feel and look for cracks on the underside of the hose. |
| 2 | PCV valve stuck open | CrankcaseVent | Look for a cracked hose. Pinch the hose lightly at idle. A good valve clicks. |
| 3 | Intake manifold gasket | IntakeManifoldGasket | Mist water. |

Sources:

- Honda's P0171 chart for the [2008 Civic 1.8](https://charm.li/Honda/2008/Civic%20L4-1.8L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0171/DTC%20Troubleshooting/) (all three spots)
- https://www.ifixit.com/Answers/View/737824/Car+%22Jerks%22+while+accelerating (2014 Civic 1.8 with a cracked clean air intake hose)

## Honda J35, 3.5 liter V6

- Covers: Pilot, Accord V6, Odyssey, and Ridgeline. The factory pages are for the 2012 Pilot and Odyssey. The brief adds the rest.
- Layout: V6, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Air intake hose from the air filter box to the throttle body | AirIntakeBoot | Flex the hose and look for cracks in its folds, also on the underside. |
| 2 | Intake manifold gaskets | IntakeManifoldGasket | Mist water. |
| 3 | PCV valve or its hose | CrankcaseVent | Look for a cracked hose. Pinch the hose lightly at idle. A good valve clicks. |
| 4 | Brake booster or its vacuum hose | BrakeBoosterHose | Pump the brake at idle and watch STFT. A spike points here. |

Sources:

- Honda's P0171 charts for the [2012 Pilot](https://charm.li/Honda/2012/Pilot%202WD%20V6-3.5L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0171/DTC%20Troubleshooting/) and the [2012 Odyssey](https://charm.li/Honda/2012/Odyssey%20V6-3.5L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0171/DTC%20Troubleshooting/) (all four spots)

## Honda B-series and D-series, and Mazda BP

See [the Honda, Mazda, and Suzuki sources](honda-mazda-suzuki-sources.md#leak-maps).

## Mitsubishi and Nissan

See [the Mitsubishi page](mitsubishi-coverage.md#leak-maps) and [the Nissan S13 page](nissan-s13-coverage.md#owner-reports-and-the-leak-maps).

## Not covered

All engines in the brief made it. These gaps remain.

- No fetched page names the TSX or the Ridgeline. Their rows rest on the shared engine.
- No fetched page names the TJ or WJ for the 4.0. Their rows rest on XJ sources.
- Forum threads on wranglerforum.com, f150ecoboost.net, and 8thcivic.com refused the fetch, so they are not used.
- The go-parts.com pages credit an AI research assistant, and bmwinsights.com, cartipsdaily.com, and 700r4transmissionhq.com read as content farms. None meets the source bar, so no spot rests on them. Kevin dropped the spots that had no better source on 2026-12-21: the N52 DISA valve seals, the B58 intercooler couplers, throttle seal, and vacuum lines, the 5.0 PCV block test and runner shafts, the EcoBoost and 5.4 cracked plastic manifolds, the K24 plenum cracks, and the Jeep 3.6 intake tube. On 2026-12-22 the second pass of the fact-check replaced two more weak sources, the E46 Vault pages, which name no author and no repair, and BMW Tuning, whose pages are general lists. Every spot that cited them has a better source.
