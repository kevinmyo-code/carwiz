package app.otto.garage.leak

import app.otto.garage.guide.HONDA_1990S_FOURS
import app.otto.garage.guide.integraFour
import app.otto.garage.playbook.civicCar
import app.otto.model.LeakingFluid

internal val HONDA_CLASSIC_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Distributor O-ring",
        fluid = LeakingFluid.EngineOil,
        cars = HONDA_1990S_FOURS,
        look = "Look under the distributor, where it meets the cylinder head. Oil there with a dry valve cover above it means the O-ring. Oil inside " +
            "the distributor cap means the distributor's own shaft seal.",
        guide = "honda-distributor-oil-leak",
        source = "https://www.hybrid-racing.com/collections/engine/products/honda-d-b-f-h-series-distributor-o-ring-30110-pa1-732",
    ),
    FluidLeak(
        part = "Valve cover gasket and spark plug seals",
        fluid = LeakingFluid.EngineOil,
        cars = HONDA_1990S_FOURS,
        look = "Look along the bottom edge of the valve cover, most of all above the distributor. Pull the plug wires too, because oil in the plug " +
            "wells usually comes from the seals under this cover. If new seals do not stop it on a single cam engine, the O-rings under the rocker arms may leak.",
        guide = null,
        source = "https://honda-tech.com/forums/honda-civic-del-sol-1992-2000-1/oil-spark-plug-tubes-1805678/",
    ),
    FluidLeak(
        part = "Cam and crank seals behind the timing belt",
        fluid = LeakingFluid.EngineOil,
        cars = HONDA_1990S_FOURS,
        look = "Look at the belt end of the engine for oil that comes out from behind the timing covers. The factory manual says to replace the " +
            "seals with the timing belt if they leak, so do both jobs at once.",
        guide = null,
        source = "https://charm.li/Acura/2000/Integra%20LS%20Coupe%20L4-1834cc%201.8L%20DOHC%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Timing%20Components/Timing%20Belt/Service%20and%20Repair/Removal%20and%20Installation/",
    ),
    FluidLeak(
        part = "Rear main oil seal",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(civicCar(1996..2000)),
        look = "Look where the engine meets the transmission. Clean it and look again after a drive, because oil from higher up runs down to the same place.",
        guide = null,
        source = "https://charm.li/Honda/2000/Civic%20EX%20Coupe%20L4-1590cc%201.6L%20SOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Rear%20Main%20Oil%20Seal%20-%20Leaks/",
    ),
    FluidLeak(
        part = "Power steering pump O-ring",
        fluid = LeakingFluid.PowerSteeringFluid,
        cars = listOf(civicCar(1992..1995)),
        look = "Look at the seam between the power steering pump's housing and its cover. Honda fixes this leak with one new O-ring, not a new pump.",
        guide = null,
        source = "https://charm.li/Honda/1995/Civic%20Coupe%20L4-1.6L%20SOHC%20%28VTEC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Power%20Steering%20Pump%20-%20Fluid%20Leak/",
    ),
    FluidLeak(
        part = "Clutch master cylinder",
        fluid = LeakingFluid.BrakeFluid,
        cars = listOf(integraFour(1994..2001)),
        look = "On a manual Integra, look inside the car above the clutch pedal, and feel the carpet below it. The clutch uses brake fluid, so the " +
            "reservoir under the hood drops too.",
        guide = "honda-classic-clutch-hydraulics",
        source = "https://charm.li/Acura/2000/Integra%20GS-R%20Coupe%20L4-1797cc%201.8L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Clutch%20Master%20Cylinder%20-%20Fluid%20Leakage/",
    ),
)
