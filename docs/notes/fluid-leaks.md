# Fluid leaks

Most fluid leaks set no trouble code, so a clean scan says nothing about them. Kevin asked on 2026-12-21 for a checkup that works without a code. The user calls and says that they smell burning oil or see a spot under the car. Otto asks what it looks like, where it is, and when it shows. Then he calls `check_fluid_leak`, tells the user where to look on that engine, asks for a photo, and offers the repair guide. There is no screen for it.

The spots, the check order, the warnings, and the guide come from tables in the app. The model only leads the conversation. [The architecture guide](../architecture.md#fluid-leaks-in-a-call) says how the parts connect.

Each spot is a `FluidLeak` in `shared/garage/.../leak/`, one file per make. The first is `BmwFluidLeaks.kt`. The warnings and the signs that tell the fluids apart are in `LeakingFluidWords.kt` in `shared/voice`. They are general car care, so they have no source rows.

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

The valve cover row covers every N52 car, but its sources are 3 Series cars. The gasket and the exhaust side are the same on the other N52 cars. That is Claude's knowledge, not a source.
