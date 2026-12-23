# Cylinder numbering

The misfire card and the leak card draw a car's engine from above. This note says where each layout and each cylinder number comes from. The table in the code is `EngineFamilies` in `shared/garage`. Only this note holds the sources.

Each number comes from a picture or a drawing in a factory manual, read on 2026-12-22. These sources replaced web articles that no maker stands behind, and every number stayed the same. An engine is in the table only when a source gives its numbering. A car whose engine is not in the table gets a plain numbered row on the misfire card, and a typical engine with the same number of cylinders on the leak card. The card says so in both cases.

"Lengthwise" means that the belt end faces the front of the car. "Crosswise" means that the belt end faces a side of the car. In every crosswise engine here, that is the right side as seen from the seats, which is the passenger side of a US car.

| Engine | How it sits | Cylinder 1 | The rest | Source |
| --- | --- | --- | --- | --- |
| BMW M52, S52 | Lengthwise | Front | 2 to 6 toward the firewall | [1998 328i](https://charm.li/BMW/1998/328i%20%28E36%29%20L6-2793cc%202.8L%20DOHC%20%28M52%29/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Firing%20Order/) |
| BMW M52TU | Lengthwise | Front | 2 to 6 toward the firewall | [1999 328i](https://charm.li/BMW/1999/328i%20%28E46%29%20L6-2793cc%202.8L%20DOHC%20%28M52%20TU%29/Repair%20and%20Diagnosis/Locations/Component%20Locations/T_Ignition%20Coils/T6151%20CYL.%201%20Ignition%20Coil/) |
| BMW M54 | Lengthwise | Front | 2 to 6 toward the firewall | [2003 325i](https://charm.li/BMW/2003/325i%20Sedan%20%28E46%29%20L6-2.5L%20%28M54%29/Repair%20and%20Diagnosis/Powertrain%20Management/Fuel%20Delivery%20and%20Air%20Induction/Fuel%20Injector/Locations/Y6101%20Cylinder%201/) |
| BMW N52 | Lengthwise | Front | 2 to 6 toward the firewall | [2010 328i](https://charm.li/BMW/2010/328i%20Sedan%20%28E90%29%20L6-3.0L%20%28N52K%29/Repair%20and%20Diagnosis/Locations/Component%20Locations/A%20-%20Z%20Component%20List/T_Ignition%20Coils/T6151%20Ignition%20Coil%2C%20Cylinder%201/) |
| BMW N54, N55 | Lengthwise | Front | 2 to 6 toward the firewall | [2010 335i, N54](https://charm.li/BMW/2010/335i%20Sedan%20%28E90%29%20L6-3.0L%20Turbo%20%28N54%29/Repair%20and%20Diagnosis/Locations/Component%20Locations/A%20-%20Z%20Component%20List/T_Ignition%20Coils/T6152%20Ignition%20Coil%2C%20Cylinder%202/), [2011 335i, N55](https://charm.li/BMW/2011/335i%20Sedan%20%28E90%29%20L6-3.0L%20Turbo%20%28N55%29/Repair%20and%20Diagnosis/Locations/Component%20Locations/A%20-%20Z%20Component%20List/T_Ignition%20Coils/T6151%20Ignition%20Coil%2C%20Cylinder%201/) |
| BMW B58 | Lengthwise | Front | 2 to 6 toward the firewall | [2011 335i, N55](https://charm.li/BMW/2011/335i%20Sedan%20%28E90%29%20L6-3.0L%20Turbo%20%28N55%29/Repair%20and%20Diagnosis/Locations/Component%20Locations/A%20-%20Z%20Component%20List/T_Ignition%20Coils/T6151%20Ignition%20Coil%2C%20Cylinder%201/), [BMW's B58 training manual](https://archive.org/download/BMWTechnicalTrainingDocuments/ST1505%20B58%20Engine/B58%20Engine.pdf) |
| Jeep 4.0 | Lengthwise | Front | 2 to 6 toward the firewall | [1999 Cherokee](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Firing%20Order/) |
| Jeep 3.6 Pentastar | Lengthwise | Front, passenger side | Odd on the passenger side, even on the driver side | [2012 Wrangler](https://charm.li/Jeep/2012/Wrangler%20V6-3.6L/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Ignition%20System/Firing%20Order/) |
| Ford 3.5 EcoBoost | Lengthwise in the F-150 and Expedition, crosswise in the Taurus and Explorer | Front of the passenger bank | 1 to 3 on the passenger bank, 4 to 6 on the driver bank | [2012 F-150](https://charm.li/Ford/2012/F%20150%204WD%20V6-3.5L%20Turbo/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Ignition%20System/Firing%20Order/Engine%20Cylinder%20Identification/), [2012 Taurus](https://charm.li/Ford/2012/Taurus%20AWD%20V6-3.5L%20Turbo/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Ignition%20System/Firing%20Order/Engine%20Cylinder%20Identification/) |
| Ford 5.0 Coyote | Lengthwise | Front of the passenger bank | 1 to 4 on the passenger bank, 5 to 8 on the driver bank | [2012 F-150](https://charm.li/Ford/2012/F%20150%204WD%20V8-5.0L/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Ignition%20System/Firing%20Order/Engine%20Cylinder%20Identification/) |
| Ford 5.4 Triton | Lengthwise | Front of the passenger bank | 1 to 4 on the passenger bank, 5 to 8 on the driver bank | [2006 F-150](https://charm.li/Ford/2006/F%20150%202WD%20Pickup%20V8-5.4L%20VIN%205/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Firing%20Order/) |
| Honda K20, K24, R18 | Crosswise | Belt end, passenger side | 2 to 4 toward the driver side | [2010 Accord](https://charm.li/Honda/2010/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Ignition%20System/Firing%20Order/) |
| Honda J35 | Crosswise | Belt end of the bank at the firewall | 1 to 3 on the firewall bank, 4 to 6 on the front bank | [2010 Accord](https://charm.li/Honda/2010/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Ignition%20System/Firing%20Order/) |

## Leak lists with no layout yet

These engines have a leak list but no layout in the table. Their leak card shows a typical engine.

- Honda B-series and D-series. [The 2010 Accord page](https://charm.li/Honda/2010/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Specifications/Mechanical%20Specifications/Ignition%20System/Firing%20Order/) numbers them too: cylinder 1 is at the belt end, which is the driver side. That is the other side from the K-series, so do not reuse its row.
- BMW B46 and B48. The engine sits lengthwise in most of these cars and crosswise in the X1, X2, and 2 Series Gran Coupe, so it needs two rows.
- Mazda BP 1.8.
- Mitsubishi 4B11T, 4B12, and 6B31.
- Nissan KA24DE.

To add one, find a page that says where cylinder 1 is, then add an `EngineFamily` and pass it to the engine's `VacuumLeakMap`.

## Less certain

- No page that was read numbers the B58. BMW's training manual says only that the timing chain is at the transmission end. The row relies on the pictures of the older BMW inline 6 engines, which all put cylinder 1 at the front.
- Ford prints the same drawing for the crosswise Taurus as for the F-150, and it does not name the firewall. Its passenger bank becomes the firewall bank by geometry, because the belt end is on the passenger side.
- Which side the intake and exhaust sit on comes from general knowledge, not from a fetched page. The card says "Simplified top view."
- A right-hand-drive car, such as the Civic Type R FD2, has its brake booster on the other side from the drawing. The numbering does not change.
- The Jeep 4.0 has one coil and a distributor up to 1999, and a coil rail shared by pairs of cylinders [from 2000](https://charm.li/Jeep/2000/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Ignition%20Coil/Description%20and%20Operation/). So its card shows no coil swap.

## Which cylinder the card marks

`misfireSpot` in `shared/garage` picks the cylinder.

1. When the code names a cylinder that no scan holds, the card marks that cylinder. P0302 is cylinder 2.
2. Otherwise the card marks the cylinders that the car's own counts single out. With no such counts, it marks the cylinders whose codes are in the latest scan. With none of those either, it marks the code's own cylinder.
3. When that leaves one cylinder, and the scans held another cylinder's code in the 14 days before the latest scan, the card says that the misfire moved.

When nothing names a cylinder, no misfire card shows.
