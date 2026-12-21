# Cylinder numbering

The misfire card and the leak card draw a car's engine from above. This note says where each layout and each cylinder number comes from. The table in the code is `EngineFamilies` in `shared/garage`, and its `numbering` field holds the same links.

All pages were fetched on 2026-12-21. An engine is in the table only when a fetched page gives its numbering. A car whose engine is not in the table gets a plain numbered row on the misfire card, and a typical engine with the same number of cylinders on the leak card. The card says so in both cases.

"Lengthwise" means that the belt end faces the front of the car. "Crosswise" means that the belt end faces a side of the car. In every crosswise engine here, that is the right side as seen from the seats, which is the passenger side of a US car.

| Engine | How it sits | Cylinder 1 | The rest | Source |
| --- | --- | --- | --- | --- |
| BMW M52, S52, M52TU | Lengthwise | Front | 2 to 6 toward the firewall | [M52 and M54](https://www.go-parts.com/garage/obd-p0206-bmw-3-series-1997-2006-m52-m54-inline) |
| BMW M54 | Lengthwise | Front | 2 to 6 toward the firewall | [M52 and M54](https://www.go-parts.com/garage/obd-p0206-bmw-3-series-1997-2006-m52-m54-inline), [coils](https://catatwo.github.io/e46vault/engine/ignition/coil-packs) |
| BMW N52 | Lengthwise | Front | 2 to 6 toward the firewall | [N52, N53, N54](https://rerev.com/firing-orders/bmw/3-0l/) |
| BMW N54, N55 | Lengthwise | Front | 2 to 6 toward the firewall | [N55](https://www.go-parts.com/garage/obd-p0301-bmw-x5-2007-2013-n55-3-0l), [N54](https://rerev.com/firing-orders/bmw/3-0l/) |
| BMW B58 | Lengthwise | Front | 2 to 6 toward the firewall | [BMW inline 6](https://www.go-parts.com/garage/obd-p0206-bmw-3-series-1997-2006-m52-m54-inline), [B58 coil swap](https://www.go-parts.com/garage/obd-p0304-bmw-340i-2016-2019-b58-3-0l) |
| Jeep 4.0 | Lengthwise | Front | 2 to 6 toward the firewall | [Jeep 4.0](https://rerev.com/firing-orders/jeep/4-0l/) |
| Jeep 3.6 Pentastar | Lengthwise | Front, passenger side | Odd on the passenger side, even on the driver side | [Pentastar](https://cartipsdaily.com/3-6-pentastar-firing-order) |
| Ford 3.5 EcoBoost | Lengthwise in the F-150 and Expedition, crosswise in the Taurus and Explorer | Front of the passenger bank | 1 to 3 on the passenger bank, 4 to 6 on the driver bank | [EcoBoost](https://fordmasterx.com/ford-3-5-ecoboost-firing-order-diagram/) |
| Ford 5.0 Coyote | Lengthwise | Front of the passenger bank | 1 to 4 on the passenger bank, 5 to 8 on the driver bank | [Coyote](https://ricksfreeautorepairadvice.com/ford-5-0-v8-engine-firing-order/) |
| Ford 5.4 Triton | Lengthwise | Front of the passenger bank | 1 to 4 on the passenger bank, 5 to 8 on the driver bank | [Triton](https://cartipsdaily.com/5-4-triton-firing-order), [F-150](https://ahgautoservice.com/what-is-the-cylinder-order-for-a-ford-f150) |
| Honda K20, K24 | Crosswise | Belt end | 2 to 4 toward the left side | [2.4](https://ricksfreeautorepairadvice.com/2-4-acura-firing-order/), [Honda](https://tpautorepair.net/which-cylinder-is-number-1-on-a-honda/) |
| Honda R18 | Crosswise | Belt end, passenger side | 2 to 4 toward the driver side | [1.8 Civic](https://www.go-parts.com/garage/obd-p0354-honda-civic-2005-2011) |
| Honda J35 | Crosswise | Belt end of the bank at the firewall | 1 to 3 on the firewall bank, 4 to 6 on the front bank | [Odyssey](https://tpautorepair.net/what-is-the-order-of-cylinders-on-a-2012-honda-odyssey/) |

## Leak lists with no layout yet

These engines have a leak list, but no page here gives their numbering. Their leak card shows a typical engine.

- Honda B-series and D-series. Their belt sits at the other end from the K-series, so do not reuse its row.
- Mazda BP 1.8.
- Mitsubishi 4B11T, 4B12, and 6B31.
- Nissan KA24DE.

To add one, find a page that says where cylinder 1 is, then add an `EngineFamily` and pass it to the engine's `VacuumLeakMap`.

## Less certain

- The M52 and M54 page does not say that the M52, S52, and M52TU have one coil on each cylinder. That comes from general knowledge.
- The B58 page tells an owner how to swap its coils and does not say where cylinder 1 is. The B58 relies on the statement about BMW inline 6 engines in general.
- The EcoBoost page does not cover the crosswise cars by name. Their card puts bank 1 at the firewall, which is how Ford's crosswise V6 engines are built. No fetched page states it.
- Which side the intake and exhaust sit on comes from general knowledge, not from a fetched page. The card says "Simplified top view."
- A right-hand-drive car, such as the Civic Type R FD2, has its brake booster on the other side from the drawing. The numbering does not change.
- The Jeep 4.0 has one coil and a distributor up to 1999, and a coil rail shared by pairs of cylinders [from 2000](https://www.go-parts.com/garage/ps-1997-2002-jeep-cherokee-ignition-coil). So its card shows no coil swap.

## Which cylinder the card marks

`misfireSpot` in `shared/garage` picks the cylinder.

1. When the code names a cylinder that no scan holds, the card marks that cylinder. P0302 is cylinder 2.
2. Otherwise the card marks the cylinders that the car's own counts single out. With no such counts, it marks the cylinders whose codes are in the latest scan. With none of those either, it marks the code's own cylinder.
3. When that leaves one cylinder, and the scans held another cylinder's code in the 14 days before the latest scan, the card says that the misfire moved.

When nothing names a cylinder, no misfire card shows.
