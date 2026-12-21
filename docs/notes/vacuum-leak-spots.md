# Vacuum leak spots

Sourced data for the vacuum leak card. The card shows a top-down engine sketch with numbered spots. Each spot names one zone from this fixed list: AirIntakeBoot, ThrottleBody, IntakeManifoldGasket, IntakeManifold, CrankcaseVent, ValveCoverVent, BrakeBoosterHose, EvapPurgeLine, SmallVacuumHoses, IntakeRunnerValve, OilFillerCap, ChargePipe, Intercooler. How each engine sits in the car, and which engines are drawn as a typical one, is in [the cylinder numbering note](cylinder-numbering.md).

All pages were fetched on 2026-12-20. A spot is listed only when a fetched page names it for that engine. A location is given only when a page states it. Most pages do not rank their spots. Where a page ranks one, the table says so. Otherwise the order is a judgment from how strongly and how often the sources name the spot.

Model years outside the sources come from the brief and are marked "brief". OBD-II years only.

Tests that need a scan tool use live data Otto already reads: short-term fuel trim (STFT) and boost.

## Generic, any engine

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Intake manifold gasket. The source calls it "number one location on many engines." | IntakeManifoldGasket | At idle, spray short bursts of carb cleaner along the gasket edge. An idle change marks the leak. |
| 2 | PCV valve and its hose | CrankcaseVent | Look for a cracked or collapsed hose. Wiggle it at idle and listen for a hiss or an idle change. |
| 3 | Brake booster hose | BrakeBoosterHose | Look for cracks and a loose fit at both ends. Listen for a hiss that changes when you press the brake. |
| 4 | Cracked intake tube between the air filter box and the throttle body | AirIntakeBoot | Squeeze and bend the tube and look for cracks, mainly on the underside. |
| 5 | EVAP purge valve stuck open | EvapPurgeLine | Pinch the purge hose at idle. If STFT falls back toward zero, the valve leaks. |

Sources:

- https://carcodefinder.com/guides/how-to-check-for-vacuum-leak/ (the five spots, intake manifold gasket ranked first)
- https://jeepfixes.com/how-to-diagnose-a-jeep-vacuum-leak/ (hiss test, carb cleaner, hose ends as common failure points)

## BMW M54, 2.5 and 3.0 liter inline 6

- Covers: E46 3 Series (2001 to 2006), Z3 and Z4, X3 and X5 of the period. Brief adds E39 and E60 5 Series and E83 X3.
- Layout: Inline6, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Crankcase vent (CCV) valve and its hoses. A failed one hisses from under the intake manifold. The lower oil return hose often perishes. | CrankcaseVent | At idle, listen for a hiss from under the intake manifold. |
| 2 | Intake boot between the airflow sensor and the throttle body | AirIntakeBoot | Look for cracks on the underside of the boot. |
| 3 | DISA intake valve O-ring | IntakeRunnerValve | At idle, spray carb cleaner around the DISA valve. An idle change marks the leak. |
| 4 | Intake manifold gaskets, which shrink with age | IntakeManifoldGasket | At idle, spray carb cleaner along the manifold edge and listen for an idle change. |
| 5 | Oil filler cap O-ring | OilFillerCap | Check the cap's rubber ring for cracks or flattening. |
| 6 | Brake booster check valve and hose | BrakeBoosterHose | Look for cracks in the hose. Listen for a hiss near the booster. |

Sources:

- https://catatwo.github.io/e46vault/problems/vacuum-leaks (all six spots on the M54, boot location, carb cleaner test)
- https://www.fcpeuro.com/blog/how-to-replace-a-bmw-330xi-pcv-system-m52tu-and-m54 (CCV hiss under the intake manifold, lower return hose)
- https://bmwtuning.co/m54-engine-problems/ (models, CCV as a vacuum leak source)

## BMW N52, 3.0 liter inline 6

- Covers: 3 Series, 5 Series, X3, X5, Z4, and 1 Series. Brief gives E90 328i, E60 528i, E83 X3, E70 X5 3.0si, E85 Z4, 2006 to 2013.
- Layout: Inline6, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Crankcase vent (PCV) diaphragm built into the valve cover | ValveCoverVent | At idle, loosen the oil cap. Strong suction, or an idle that smooths with the cap off, points here. Listen for a whistle near the valve cover that changes with RPM. |
| 2 | Intake boots | AirIntakeBoot | Squeeze the boots and look for cracks. |
| 3 | DISA valve seals | IntakeRunnerValve | At idle, spray carb cleaner around the DISA valve and listen for an idle change. |
| 4 | Oil cap seal | OilFillerCap | Check the cap's rubber seal for cracks or flattening. |
| 5 | Intake manifold gaskets | IntakeManifoldGasket | At idle, spray carb cleaner along the manifold edge and listen for an idle change. |
| 6 | Brake booster hose | BrakeBoosterHose | Look for cracks. Listen for a hiss near the booster. |

Sources:

- https://bmwinsights.com/bmw-n52-rough-idle-causes/ (the six spots, models)
- https://bmwinsights.com/bmw-n52-pcv-failure-symptoms/ (PCV in the valve cover, oil cap test, whistle)

## BMW N54 and N55, 3.0 liter inline 6 turbo

- Covers: N54 in the E90, E92, and E93 335i and 335is. N55 in the F30 and F34 335i and the F32 and F33 435i. Brief adds 135i, 535i, and X5 and X6 35i.
- Layout: Inline6, turbocharged. The N54 has two turbos, the N55 one.
- These are boost leaks, so most show up under load, not at idle.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Plastic charge pipe, which splits | ChargePipe | Look for cracks along the pipe. Run a boost leak test with a tester. |
| 2 | Intercooler connections and O-rings | Intercooler | Boost leak test. Listen for a hiss at the intercooler joints. |
| 3 | Diverter valves with a torn diaphragm | ChargePipe | Boost leak test. Listen for a hiss at each diverter valve. |
| 4 | PCV check valve in the valve cover | ValveCoverVent | Boost leak test. Air escaping inside the valve cover points here. |
| 5 | Charge pipe to throttle body joint, and the throttle body gasket | ThrottleBody | Boost leak test. Listen at the throttle body. |
| 6 | Small vacuum lines from the brake booster to the boost canisters, solenoids, and wastegates, and from the diverter valves to the intake manifold | SmallVacuumHoses | Look for cracked lines. The source says cracks can be hard to spot. |

Boost leak test, per the Turner N55 page: cap the turbo inlet, take off the oil filler cap so the crankcase does not pressurize, and feed shop air up to 20 psi. A drop of 1 psi per second or slower means the system seals.

Sources:

- https://www.turnermotorsport.com/p-641167-n54-turbo-boost-leak-tester/ (N54 models, intercooler, diverter valves, intake manifold)
- https://www.turnermotorsport.com/p-60287176-turbo-boost-leak-testers-single-turbo-boost-leak-tester-n55-bmw-f30-f32-f33-f34/ (N55 models, split charge pipes, intercooler O-rings, diverter valve diaphragms, PCV check valve, throttle body gaskets, test pressure)
- https://www.torquecars.com/bmw/n55-problems.php (charge pipes split at the joints, intercooler connections as the weak spot)
- https://g42.bimmerpost.com/forums/showthread.php?p=16811900 (N54 cracked charge pipe, vacuum lines, charge pipe to throttle body joint)

## BMW B58, 3.0 liter inline 6 turbo

- Covers: 340i, 440i, 540i, M340i, M440i, X3 M40i, X4 M40i, Z4 M40i, and Toyota GR Supra 3.0. Brief adds M240i and X5 40i, 2016 and later.
- Layout: Inline6, turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Charge pipe connections and clamps | ChargePipe | Listen for a hiss or whistle under boost. A sound in the engine bay points to the charge pipe or throttle body. Look for loose clamps and oil residue. |
| 2 | Intercooler couplers and end tanks | Intercooler | A sound near the front bumper points to the intercooler or lower piping. With the undertray off, look for a split coupler or loose clamp. |
| 3 | Throttle body seal | ThrottleBody | Smoke or pressure test, listening at the throttle body. |
| 4 | Vacuum and pressure reference lines | SmallVacuumHoses | Look for cracked or loose lines. |
| 5 | PCV system built into the valve cover | ValveCoverVent | Listen for a whistle near the valve cover. Rough running with no other cause points here. |

With a scan tool, compare requested and actual boost. The source says a large gap strongly supports a leak.

Sources:

- https://bmwinsights.com/bmw-340i-boost-leak-symptoms/ (spots 1 to 4, sound location, boost comparison)
- https://bmwinsights.com/bmw-b58-common-problems/ (models, charge pipe leaks, PCV in the valve cover)

## Jeep 4.0 liter inline 6

- Covers: XJ Cherokee. Brief adds 1996 to 2001 XJ, 1997 to 2006 TJ Wrangler, and 1999 to 2004 WJ Grand Cherokee, which use the same 4.0 (inferred, no fetched page names them).
- Layout: Inline6, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Brake booster check valve and the large hose from the intake to the booster | BrakeBoosterHose | Pull the check valve and blow through it. Air should pass one way only. |
| 2 | Crankcase vent (CCV) elbow and line at the rear, where it runs to the intake manifold | CrankcaseVent | Look for a cracked elbow or hose. Wiggle it at idle and listen for a change. |
| 3 | Large bellows tube into the throttle body | AirIntakeBoot | Look for cracks and check it is seated fully. |
| 4 | Small vacuum hoses off the intake, mainly at their ends | SmallVacuumHoses | Look for cracks, dry rot, and hoses slipped off their fittings. |
| 5 | Intake manifold gasket, and a loose rear manifold bolt | IntakeManifoldGasket | At idle, spray carb cleaner along the manifold edge and listen for an idle change. |
| 6 | Throttle body gasket, where it bolts to the intake manifold | ThrottleBody | At idle, spray carb cleaner at the throttle body base and listen for an idle change. |

Sources:

- https://naxja.org/threads/beginners-guide-to-hunting-down-a-vacuum-leak-101-bad-idle.1093870/ (all six spots on the XJ, check valve blow test, rear manifold bolt)
- https://jeepfixes.com/how-to-diagnose-a-jeep-vacuum-leak/ (booster hose, PCV hose, hose ends, carb cleaner test)

## Jeep 3.6 Pentastar V6

- Covers: JK Wrangler (2012 to 2018) and JL Wrangler (2018 and later), WK2 Grand Cherokee (2011 and later, brief). Sources name the 2012, 2015, and 2016 Wrangler and the 2014 to 2021 Grand Cherokee.
- Layout: V6, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Intake manifold gaskets, which go hard and crack. Ranked high probability. | IntakeManifoldGasket | At idle, spray brake cleaner around the manifold sealing area and listen for an idle change. |
| 2 | PCV valve or its hose, at the back of a valve cover. Sources disagree on which side. | CrankcaseVent | Listen for a whistle or hiss. Look for a cracked hose. |
| 3 | Air intake tube, with hairline cracks that open under load | AirIntakeBoot | Squeeze and bend the tube and look for cracks. |
| 4 | Brake booster diaphragm | BrakeBoosterHose | Pinch the booster hose at idle. If STFT drops at once, the booster leaks. |
| 5 | EVAP purge valve stuck open | EvapPurgeLine | Pinch the purge hose at idle. If STFT returns to normal, the valve leaks. |

Sources:

- https://www.go-parts.com/garage/obd-p0171-jeep-grand-cherokee-2014-2021 (all five spots, gasket ranking, PCV on the passenger side valve cover, booster and purge tests)
- https://sparrowcar.com/blog/3-6-pentastar-pcv-valve-location-symptoms-and-replacement/ (Wrangler PCV on the driver side valve cover near the rear, whistle from a failed PCV)
- http://w.wanderingtrail.com/Mechanical/PCVreplace/PCVreplace.html (JK PCV on the back side of a valve cover; the page names both sides)

## Ford 3.5 EcoBoost V6

- Covers: F-150 (first generation 2011 to 2016, second generation 2017 and later) and Taurus 2010 to 2019. Brief adds Expedition and Explorer Sport.
- Layout: V6, twin turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Intercooler silicone boots, which join the hard charge pipes to the intercooler and intake manifold. The source calls them the most common leak point. | Intercooler | Boost leak test. While pressurized, flex each boot to open hidden cracks. |
| 2 | Charge pipe joints: turbo to pipe, pipe to intercooler, intercooler to intake manifold | ChargePipe | Boost leak test. Listen and feel at each joint. Check each clamp is tight. |
| 3 | Intercooler core, which a stone can puncture | Intercooler | Boost leak test. Look for damaged fins on the core. |
| 4 | Cracked plastic intake manifold. Ranked high probability for vacuum leaks. | IntakeManifold | Smoke test, or listen for a hiss at idle around the manifold. |
| 5 | Vacuum hoses or PCV system. Ranked medium. | CrankcaseVent | Look for cracked hoses. Listen for a hiss at idle. |
| 6 | Throttle body gasket. Ranked low. | ThrottleBody | Listen for a hiss at the throttle body. |

Sources:

- https://apextechnation.com/articles/ford-f150-ecoboost-p0299-turbo-underboost (spots 1 to 3, boots ranked first among boost leaks, F-150 generations, boost leak and flex tests)
- https://www.go-parts.com/garage/obd-p2282-ford-taurus-2010-2019-3-5l-ecoboost (spots 4 to 6 and their ranking, on the same 3.5 EcoBoost)

## Ford 5.0 Coyote V8

- Covers: Mustang GT (2011 and later) and F-150 (2011 and later, brief). Sources name the 2015 to 2023 Mustang and the 2018 to 2020 F-150.
- Layout: V8, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Intake manifold gaskets. Ranked high probability. | IntakeManifoldGasket | At idle, spray brake cleaner along the gasket edge and listen for an idle change. |
| 2 | PCV hoses at the back of the intake manifold and on the driver side valve cover | CrankcaseVent | Look for cracked or loose hoses. Listen for a hiss near the driver side valve cover. |
| 3 | PCV valve inside the valve cover, with a failed diaphragm | ValveCoverVent | Block the PCV inlet at the intake manifold. If fuel trims fall toward zero, the valve cover PCV leaks. |
| 4 | Air intake tube between the airflow sensor and the throttle body | AirIntakeBoot | Look for cracks or a loose clamp. |
| 5 | Brake booster hose | BrakeBoosterHose | Listen for a hiss near the booster. Watch fuel trims while you press the brake. |
| 6 | Intake runner control (IMRC) shafts at the rear of the manifold, 2018 and later | IntakeRunnerValve | Smoke test around the IMRC shafts. |

Sources:

- https://www.go-parts.com/garage/obd-p0174-ford-mustang-2015-2023-coyote-5-0l (gasket and PCV ranking, PCV diaphragm test, driver side PCV hoses, booster hose, IMRC shafts)
- https://www.go-parts.com/garage/obd-p0171-ford-f-150-2018-2020-5-0l-coyote (PCV lines at the back of the intake manifold, intake tube, booster)

## Ford 5.4 3V Triton V8

- Covers: F-150 (2004 to 2008 in the sources, 2004 to 2010 per the brief) and Expedition.
- Layout: V8, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | PCV hose rubber elbow at the back of the intake manifold, near the firewall on the driver side. Ranked high probability. | CrankcaseVent | Feel the elbow for tears or dry rot. Listen for a hiss there. |
| 2 | Brake booster hose at the rear of the intake manifold. On 2004 and 2005 it has no clamp and can fall off. A torn booster diaphragm also leaks. | BrakeBoosterHose | Check the hose is on. Watch fuel trims while you press the brake. A jump points to the booster. |
| 3 | Vacuum line at the back of the engine that came off | SmallVacuumHoses | Look for disconnected lines at the back of the engine. |
| 4 | Intake manifold gaskets | IntakeManifoldGasket | With the engine cold, start it and spray carb cleaner along the gaskets. An RPM change marks the leak. Do not spray a hot engine. |
| 5 | Cracked or porous plastic intake manifold | IntakeManifold | Smoke test. A clue is trims that improve as the engine warms. |

Sources:

- https://www.go-parts.com/garage/obd-p0171-ford-f-150-2004-2008-5-4l-3v (all five spots, elbow location and ranking, booster hose, trim tests)
- https://troubleshootmyvehicle.com/ford/4.6L-5.4L/troubleshooting-p0171-and-p0174-page-3 (PCV elbow as the most common vacuum leak, cold carb spray test, F-150 and Expedition coverage)

## Honda K20 and K24, 2.0 and 2.4 liter inline 4

- Covers: CR-V (2007 to 2011), Accord 4 cylinder (2006 to 2007 and 2013 to 2017), Element (2007 to 2011), and Acura CSX. One source names the 2006 to 2015 Civic for the intake boot, which includes the Civic Si. Brief adds the TSX and the other CR-V and Accord years.
- Layout: Inline4, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Air intake hose between the air filter box and the throttle body. Ranked high probability, and the most common P0171 cause on the 2.4. | AirIntakeBoot | Bend the hose and look for cracks, mainly on the underside. |
| 2 | PCV hose, which runs under the intake manifold. Ranked medium. | CrankcaseVent | Wiggle the hose at idle and listen for an idle change. Or pinch it and watch STFT drop. |
| 3 | Intake manifold plenum cracks and its gasket | IntakeManifoldGasket | Look for hairline cracks at the seams, corners, bolt holes, and vacuum port nipples. Listen for a hiss. |
| 4 | Brake booster or its vacuum line | BrakeBoosterHose | Pump the brake at idle and watch STFT. A big spike points here. |
| 5 | EVAP purge valve stuck open | EvapPurgeLine | Pinch the purge hose at idle. If STFT falls to zero, the valve leaks. |

Sources:

- https://www.go-parts.com/garage/obd-p0171-honda-cr-v-2007-2011-k24z1-2-4l (all five spots, hose and PCV locations, ranking, tests)
- https://www.go-parts.com/garage/obd-p0171-honda-accord-2013-2017 (intake duct as the most common cause on the 2.4, PCV pinch test, booster line)
- https://www.go-parts.com/garage/engine-intake-manifold-honda-accord-honda-cr-v-acura-csx-2006-2011 (plenum cracks and where to look, K24 and K20 models)
- https://cartipsdaily.com/honda-p0171-code (intake boot most common on the 2006 to 2015 Civic, cracks on the underside)

## Honda R18, 1.8 liter inline 4

- Covers: Civic 2006 to 2015, not the Si. The sources name the Civic, not the R18 code.
- Layout: Inline4, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Clean air intake hose, also called the intake boot. The source calls it the single most common P0171 fix on the 2006 to 2015 Civic. | AirIntakeBoot | Feel and look for cracks on the underside of the hose. |
| 2 | PCV valve stuck open | CrankcaseVent | Pull the valve and shake it. Look for a cracked hose. |
| 3 | Intake manifold gaskets, brittle on high mileage cars | IntakeManifoldGasket | At idle, spray carb cleaner along the manifold edge and listen for an idle change. |

Spots 2 and 3 are stated for Hondas in general, not for the Civic alone.

Sources:

- https://cartipsdaily.com/honda-p0171-code (all three spots, boot ranked most common on the Civic)
- https://www.ifixit.com/Answers/View/737824/Car+%22Jerks%22+while+accelerating (2014 Civic 1.8 with a cracked clean air intake hose)
- https://www.700r4transmissionhq.com/p0171-honda-civic/ (Civic intake hose and intake manifold gasket)

## Honda J35, 3.5 liter V6

- Covers: Pilot (2009 to 2015) and Accord V6 (2013 to 2017). Brief adds the Odyssey and Ridgeline.
- Layout: V6, not turbocharged.

| # | Spot | Zone | Check at home |
| --- | --- | --- | --- |
| 1 | Large rubber air intake hose from the air filter box to the throttle body. Cracks form in its accordion folds. Ranked high probability. | AirIntakeBoot | Flex the hose and look for cracks, mainly on the underside near the throttle body. |
| 2 | Intake manifold gaskets | IntakeManifoldGasket | At idle, spray brake cleaner around the manifold gaskets and listen for an idle change. |
| 3 | PCV valve hose | CrankcaseVent | Look for a cracked hose. Shake the valve and listen for a rattle. |
| 4 | Brake booster or its vacuum hose | BrakeBoosterHose | Pump the brake at idle and watch STFT. A spike points here. |

Sources:

- https://www.go-parts.com/garage/obd-p0171-honda-pilot-2009-2015-j35z4-3-5l (all four spots, hose location and ranking, tests)
- https://www.go-parts.com/garage/obd-p0171-honda-accord-2013-2017 (the same spots for the Accord V6)

## Honda B-series and D-series, and Mazda BP

See [the Honda, Mazda, and Suzuki sources](honda-mazda-suzuki-sources.md#leak-maps).

## Mitsubishi and Nissan KA24DE

See [the Mitsubishi page](mitsubishi-coverage.md#leak-maps) and [the Nissan S13 page](nissan-s13-coverage.md#owner-reports-and-the-leak-map).

## Not covered

All engines in the brief made it. These gaps remain.

- No fetched page names the Civic Si, the TSX, the Odyssey, or the Ridgeline. Their rows rest on the shared engine.
- No fetched page names the TJ or WJ for the 4.0. Their rows rest on XJ sources.
- Forum threads on wranglerforum.com, f150ecoboost.net, and 8thcivic.com refused the fetch, so they are not used.
