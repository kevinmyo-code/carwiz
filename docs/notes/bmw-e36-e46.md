# BMW E36 and E46 knowledge

This note records what each source confirmed for the playbook variants, leak maps, and repair guides that cover the US BMW E36 (1996-1999) and E46 (1999-2006). It also lists the candidates that were dropped. The entries follow the rules in [playbook variants](playbook-variants.md) and [repair guides](repair-guides.md). Written 2026-12-21.

## Which cars match

The sets are in `BmwCars.kt`. They use the model names that vPIC returns.

| Set | Cars |
| --- | --- |
| `E36_SIXES` | 328i 1996-1998, 323iS and 323iC 1998-1999, 328iS and 328iC 1996-1999 |
| `E36_M3` | M3 1996-1999 |
| `M44_FOURS` | 318i, 318iS, and 318iC 1996-1998, 318ti 1996-1999, and a Z3 1996-1998 whose engine is known to be 1.9 liters |
| `E46_M52TU` | 323i, 323Ci, 328i, and 328Ci 1999-2000 |
| `E46_M54` | 325i, 325xi, 330i, and 330xi 2001-2005, 325Ci and 330Ci 2001-2006 |
| `E46_SIXES` | Both E46 sets above, and "3 Series" 2000-2005 |
| `E46_M3` | M3 and M3Ci 2001-2006 |

- A 1999 328i is an E46. A 1999 328iS is an E36.
- `E46_SIXES` used to include the 2006 325i, 325xi, 330i, and 330xi. Those cars are E90s with the N52 engine, so the set now stops at 2005 for them.
- vPIC does not tell the SULEV 325i and 325Ci, which have the M56 engine, from the M54 cars. Text that applies only to the SULEV cars says so.
- The names that vPIC gives the E46 wagons were not checked.

## Bulletins

NHTSA has no PDF for any of these communications. "Summary" means that only the NHTSA summary was read. BMW names its own fault codes, so every P code in this table is inferred from the meaning of the BMW fault, or from the part when the summary names no fault.

| Cars | Codes | NHTSA id | What the source confirmed |
| --- | --- | --- | --- |
| E46 M54 to 2005, Z4 2003-2005 | P0171, P0174 | 10032812, summary | BMW faults 2882 and 2883, mixture too lean. The possible causes are the wrong air filter, unmetered air, or a bad airflow sensor. |
| E46 M52TU | P0171, P0174 | 633492, summary | Emissions recall 02E-A01 for early failure of the crankcase vent hose. The summary names no fault. That a split hose makes the engine run lean is our inference. |
| 325Ci 2005-2006, SULEV only | P0411, P0491 | 10024511, SI B12 13 07 | Emissions recall 07E-A03, BMW fault 2761. The dealer replaces the check valve, a vacuum line, and a vacuum hose. Built 06/22/2005 to 05/20/2006. |
| E46 M3 2001-2003 | P0300 to P0306 | 10002150, SI B12 08 03 | The insulation in Bremi coils breaks down. The text gives the all-black housing, the date stamp, the week 42 of 2002 limit, and the rule to replace all six. The match of the bulletin number to the NHTSA id is inferred from the summary and the build dates. |
| E46 M3 | P0420, P0430 | 10032574, SI B12 22 08 | Emissions recall 08E-A03. The original software can judge the converters wrongly. The dealer reprograms the computer. |
| M44 cars, 1997 | P0420 | 619677, summary | The converter rattles and may turn on the check engine light. BMW replaces it under an emissions recall. Built January to August 1997. |
| M44 cars | P0505 to P0507 | 600536, summary | The idle control valve binds and whistles. The summary gives no fix, so Otto gives none. |

## Owner reports

Fuel trim, misfire count, and coil swap tests are standard tests. The linked pages do not all state them.

| Cars | Codes | Finding | What the sources confirmed |
| --- | --- | --- | --- |
| E46 sixes | P0300 to P0306 | Old coils, worn plugs, or oil in the plug wells | [E46 Vault](https://catatwo.github.io/e46vault/problems/ignition-coils) and [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/16-ENGINE-Tackling_Your_Valve_Cover/16-ENGINE-Tackling_Your_Valve_Cover.htm). [FCP Euro](https://www.fcpeuro.com/blog/how-to-replace-a-bmw-330xi-pcv-system-m52tu-and-m54) ties a random misfire and a hiss to a split vent hose. |
| E46 sixes | P0011, P0012, P0014, P0015, P1519, P1520 | Hardened VANOS seals | [E46 Vault](https://catatwo.github.io/e46vault/problems/vanos) names P0011, P0012, P0015, and P1519. [Beisan Systems](https://beisansystems.com/?p=120) names P1520 and gives the solenoid test for 1999 and 2000 cars. P0014 is our addition. Beisan sells the seal kit. |
| E46 sixes | P1397 | Exhaust camshaft sensor, then VANOS seals | [Beisan Systems](https://beisansystems.com/?p=120) names the code and both causes. |
| E46 sixes | P0340, P0341, P0344, P0365, P0366, P0369 | Failed or aftermarket camshaft sensor | [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/19-FUEL-Camshaft_Sensor_Replacement/19-FUEL-Camshaft_Sensor_Replacement.htm) and its [testing article](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/106-FUEL-Camshaft_Sensor_Testing/106-FUEL-Camshaft_Sensor_Testing.htm). |
| E46 sixes | P0335, P0336, P0339 | Crankshaft sensor or its wiring | [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/21-FUEL-Crankshaft_Sensor_Replacement/21-FUEL-Crankshaft_Sensor_Replacement.htm) gives the location and the signs. Readers there replaced the sensor without a fix. The engine speed test is ours. |
| E46 sixes | P0411, P0491, P0492 | Crumbled vacuum hoses, then the check valve | [BMW CCA](https://www.bmwcca.org/node/109276), on a 2003 530i with the same M54 engine, and [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/27-FUEL-Replacing_Your_Secondary_Air_Components/27-FUEL-Replacing_Your_Secondary_Air_Components.htm). |
| E46 sixes | P0442, P0455, P0456 | Purge valve, or a rusted vent hose connector at the rear right wheel | Two ZHP Mafia threads, [6082](https://www.zhpmafia.com/forums/archive/index.php/t-6082.html) and [13365](https://www.zhpmafia.com/forums/archive/index.php/t-13365.html). |
| E46 sixes | P0505, P0506, P0507 | Vacuum leak, then a sticking idle control valve | [E46 Vault](https://catatwo.github.io/e46vault/engine/intake/idle-control). It covers the M54. |
| E46 sixes | P0101, P0102 | Vacuum leak or wiring before the airflow sensor | [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/22-FUEL-Mass_Air_Flow_Sensor_Replacement/22-FUEL-Mass_Air_Flow_Sensor_Replacement.htm) gives the idle and high rpm split. [E46 Vault](https://catatwo.github.io/e46vault/engine/intake/maf-sensor) names oiled filters. The two disagree on cleaning the sensor, so Otto does not advise it. |
| E46 M3 | P0300 to P0306 | Oil in the plug wells, coils, plugs | [FCP Euro](https://www.fcpeuro.com/blog/how-to-replace-s54-valve-cover-gaskets) and [one owner's fix](https://nam3forum.com/forums/forum/main-forum/e46-2001-2006/26646-feedback-on-codes-engine-mis-fire). |
| E36 sixes and M3 | P0171, P0174 | Cracked intake boot, then gaskets and breather hoses | [Pelican Parts](https://www.pelicanparts.com/bmw/techarticles/101-Projects-12-Intake-Manifold/101-Projects-12-Intake-Manifold.htm). It describes a rough idle and names no code. |
| E36 sixes and M3 | P0340, P0341, P0344 | Aftermarket camshaft sensor | [Bimmerforums](https://www.bimmerforums.com/forum/showthread.php?p=30231495), where one aftermarket sensor did later hold. [A second thread](https://www.bimmerforums.com/forum/archive/index.php/t-2465724.html) is the 1998 328iC with a bad crankshaft sensor. |
| E36 sixes and M3 | P0300 to P0306 | Oil in the plug wells, or a missing coil ground strap | Pelican Parts on [plugs](https://www.pelicanparts.com/BMW/techarticles/E36-Spark-Plugs/E36-Spark-Plugs.htm) and the [valve cover](https://www.pelicanparts.com/BMW/techarticles/E36-valve-cover/E36-Valve-Cover.htm), and [BMW Tuning](https://bmwtuning.co/m52-engine-problems/). |
| E36 sixes and M3 | P0505, P0506, P0507 | Dirty idle control valve | [BMW Tuning](https://bmwtuning.co/m52-engine-problems/). The check for a stuck valve is from a Pelican Parts staff reply. |
| M44 cars | P0171 | Crankcase vent valve and hose, idle valve tubing | [BimmerSport](https://bimmersport.co.nz/topic/65287-m44-engine-vacuum-leak-help) and [UnixNerd](https://www.unixnerd.co.uk/m42.html). This entry has the weakest support. The new vent valve smoothed the idle but a hiss stayed, and UnixNerd saw the bad tubing on one engine. |
| M44 cars | P0340, P0341, P0344 | Weak camshaft sensor | [ZRoadster](https://zroadster.org/threads/some-m44-help-please.21480). Several owners fixed their cars with a sensor. The car that started the thread was not fixed by one, and its owner then found the sensor plate out of place. |

## Leak maps

| Map | Sources |
| --- | --- |
| BMW M52 or S52 | The Pelican Parts intake manifold article above |
| BMW M44 | The BimmerSport and UnixNerd pages above, and [Bimmerforums](https://www.bimmerforums.com/forum/showthread.php?p=28711977) for the DISA diaphragm and the injector vacuum lines. That thread ends without a fix. |
| BMW M52TU | The FCP Euro vent article, the Pelican Parts [intake duct article](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/23-FUEL-Air_Intake_Ducts_Replacement/23-FUEL-Air_Intake_Ducts_Replacement.htm), and the Pelican Parts intake manifold article |

## Repair guides

A time that starts with "Plan" is our estimate. The other times come from the source, except those of the two spark plug guides and the split between the two sensors in the camshaft sensor guide.

| Id | Source | Notes |
| --- | --- | --- |
| `e46-crankcase-vent` | [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/12-ENGINE-Crankcase_Breather_Valve_Replacement/12-ENGINE-Crankcase_Breather_Valve_Replacement.htm) | It gives no torque values. |
| `e46-disa-valve` | [ECS Tuning](https://blog.ecstuning.com/bmw-m54-disa-valve-installation-instructions/) | M54 only. The page gives 10 newton meters and the loose pin warning. |
| `e46-valve-cover-gasket` | [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/16-ENGINE-Tackling_Your_Valve_Cover/16-ENGINE-Tackling_Your_Valve_Cover.htm) | The article gives no torque, a staff reply says 10 newton meters, and Beisan Systems says 8. The guide says to use the factory torque. The later coils without bolts and the separate M56 gasket set are from Beisan Systems. |
| `e46-oil-filter-housing-gasket` | [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/11-ENGINE-Oil_Filter_Housing_Gasket_Replacement/11-ENGINE-Oil_Filter_Housing_Gasket_Replacement.htm) | Staff and readers give torques that conflict, so the guide gives none. |
| `e46-vanos-seals` | [Beisan Systems](https://beisansystems.com/?p=120) | The page gives every torque and part number. The warning not to turn the engine is our addition. |
| `e46-camshaft-sensor` | [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/19-FUEL-Camshaft_Sensor_Replacement/19-FUEL-Camshaft_Sensor_Replacement.htm) | The article lists the 323 and 325. The 328 and 330 are included because they share the engine families. |
| `e46-cooling-overhaul` | [E46 Vault](https://catatwo.github.io/e46vault/maintenance/diy/cooling-system-overhaul/) | See [the E46 cooling guide](#why-the-e46-cooling-guide-is-back). |
| `e46-spark-plugs` | [E46 Vault](https://catatwo.github.io/e46vault/maintenance/diy/spark-plugs/) | The page gives the plug types, the socket, and 25 newton meters. It calls anti-seize optional, and the guide leaves it out. |
| `s54-valve-cover-gasket` | [FCP Euro](https://www.fcpeuro.com/blog/how-to-replace-s54-valve-cover-gaskets) | The page gives the part numbers, the three torque stages, and the 24 hour cure. |
| `e36-water-pump-thermostat` | [Grassroots Motorsports](https://grassrootsmotorsports.com/forum/grm/e36-cooling-system-overhaul-notes/13016/page1) | The write-up is for a 1997 328iS. The M3 is left out because Pelican Parts says that its bleed screw is on the thermostat housing. |
| `e36-spark-plugs` | [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/E36-Spark-Plugs/E36-Spark-Plugs.htm) | The page gives 25 newton meters and says not to use anti-seize. |
| `e36-valve-cover-gasket` | [Pelican Parts](https://www.pelicanparts.com/BMW/techarticles/E36-valve-cover/E36-Valve-Cover.htm) | The page gives 89 inch-pounds. A reader comment gives the order from the center outward. |

### Why the E46 cooling guide is back

[The repair guide notes](repair-guides.md#candidates-that-were-dropped) dropped this job on 2026-12-20 because the E46 Vault page put the bleed screw on the thermostat housing. The page read on 2026-12-21 puts it on the expansion tank, which is correct for this car.

## Dropped candidates

- **E46 converter codes, P0420 and P0430, except on the M3.** No page gave a pattern beyond the general playbook.
- **E46 oxygen sensor and knock sensor codes.** No page gave a pattern for these cars.
- **E36 secondary air, EVAP, oxygen sensor, and converter codes on the sixes.** Each search found single stories or threads with no fix.
- **E36 crankshaft sensor as its own entry.** One owner's story was found. It is a next step in the E36 camshaft sensor entry.
- **Codes for E36 cooling failures.** No source tied the plastic pump impeller or the radiator neck to a code, so the cooling guide covers them.
- **M44 repair guides.** No complete write-up was found.
- **M44 and M52 misfire bulletins, NHTSA 50632, 52259, and 52257.** The summaries give no cause.
- **E46 crankshaft sensor and intake boot guides.** The Pelican Parts pages leave out how to put the parts back.
- **E36 camshaft sensor guide.** FCP Euro has a usable page for the 328iS. The job needs the oil filter housing off, and 12 guides already cover the more common jobs.
- **M54 valve covers that break in the cold, NHTSA 10037010.** The summary names no code.
- **Fuel tank leak pump, NHTSA 616140.** The summary gives BMW fault 142 and no fix.
- **Vent hose that rubs on an air conditioning line, NHTSA 10028525, and idle actuator fault 2B23, NHTSA 10030625.** The summaries do not say which engine.
- **M3 rod bearings.** They set no code.
