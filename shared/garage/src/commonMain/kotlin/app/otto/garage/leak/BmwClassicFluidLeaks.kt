package app.otto.garage.leak

import app.otto.garage.playbook.E36_M3
import app.otto.garage.playbook.E36_SIXES
import app.otto.garage.playbook.E46_M3
import app.otto.garage.playbook.E46_M54
import app.otto.garage.playbook.E46_SIXES
import app.otto.garage.playbook.M44_FOURS
import app.otto.garage.playbook.madeIn
import app.otto.model.LeakingFluid

private const val OIL_IN_THE_PLUG_WELLS =
    "Look along the edge of the valve cover on top of the engine. Oil can also get into the spark plug wells under the coils, " +
        "or drip on the exhaust and smell burnt."

private const val POWER_STEERING_RESERVOIR_HOSES =
    "Look at the round power steering fluid reservoir and the hoses that push onto the bottom of it. The rubber swells and the " +
        "crimped clamps loosen, so the hose ends get wet and oil and dirt collect below."

private const val PLASTIC_THAT_CRACKS_WITH_AGE =
    "Look at the plastic coolant tank and the plastic ends of the radiator for cracks, wet spots, or dried coolant. The heat makes that plastic crack with age."

private const val E36_COOLING_FAILURES = "https://www.fcpeuro.com/blog/notoriously-unreliable-cooling-systems"

internal val BMW_CLASSIC_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Valve cover gasket",
        fluid = LeakingFluid.EngineOil,
        cars = E36_SIXES + E36_M3,
        look = OIL_IN_THE_PLUG_WELLS,
        guide = "e36-valve-cover-gasket",
        source = "https://www.pelicanparts.com/BMW/techarticles/E36-valve-cover/E36-Valve-Cover.htm",
    ),
    FluidLeak(
        part = "Oil filter housing gasket",
        fluid = LeakingFluid.EngineOil,
        cars = E36_SIXES + E36_M3,
        look = "Look at the block behind the alternator, where the oil filter housing bolts on. Nearly every BMW six from these years leaks there in the end.",
        guide = "e36-oil-filter-housing-gasket",
        source = "https://www.bimmerworld.com/Engine/Gaskets/Oil-Filter-Housing-Gasket-OEM-E36-E46-E39-X3-X5-Z3-Z4-11421719855.html",
    ),
    FluidLeak(
        part = "Plastic coolant tank and radiator ends",
        fluid = LeakingFluid.Coolant,
        cars = E36_SIXES + E36_M3,
        look = PLASTIC_THAT_CRACKS_WITH_AGE,
        guide = "e36-water-pump-thermostat",
        source = E36_COOLING_FAILURES,
    ),
    FluidLeak(
        part = "Valve cover gasket",
        fluid = LeakingFluid.EngineOil,
        cars = M44_FOURS,
        look = "Look along the edge of the valve cover on top of the engine, and for oil running down the block below it. Oil can also get into the spark plug wells.",
        guide = "m44-valve-cover-gasket",
        source = "https://www.turnermotorsport.com/p-6594-11121721876-genuine-bmw-part/",
    ),
    FluidLeak(
        part = "Plastic coolant tank and radiator ends",
        fluid = LeakingFluid.Coolant,
        cars = M44_FOURS,
        look = PLASTIC_THAT_CRACKS_WITH_AGE,
        guide = "m44-water-pump-thermostat",
        source = E36_COOLING_FAILURES,
    ),
    FluidLeak(
        part = "Valve cover gasket",
        fluid = LeakingFluid.EngineOil,
        cars = E46_M54,
        look = OIL_IN_THE_PLUG_WELLS,
        guide = "e46-valve-cover-gasket",
        source = "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/16-ENGINE-Tackling_Your_Valve_Cover/16-ENGINE-Tackling_Your_Valve_Cover.htm",
    ),
    FluidLeak(
        part = "Valve cover gasket and plug tube seals",
        fluid = LeakingFluid.EngineOil,
        cars = E46_M3,
        look = OIL_IN_THE_PLUG_WELLS,
        guide = "s54-valve-cover-gasket",
        source = "https://www.fcpeuro.com/blog/how-to-replace-s54-valve-cover-gaskets",
    ),
    FluidLeak(
        part = "Oil filter housing gasket",
        fluid = LeakingFluid.EngineOil,
        cars = E46_SIXES,
        look = "Look at the front left of the engine, around the alternator and the power steering pump. The oil runs down that side and can look like an oil pan leak.",
        guide = "e46-oil-filter-housing-gasket",
        source = "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/11-ENGINE-Oil_Filter_Housing_Gasket_Replacement/11-ENGINE-Oil_Filter_Housing_Gasket_Replacement.htm",
    ),
    FluidLeak(
        part = "Expansion tank",
        fluid = LeakingFluid.Coolant,
        cars = E46_SIXES,
        look = "Look at the plastic coolant tank beside the radiator for cracks, wet spots, or dried coolant. An old tank can crack, lose its coolant, and overheat the engine.",
        guide = "e46-cooling-overhaul",
        source = "https://bimmerworld.com/Cooling/Expansion-Tanks/Coolant-Expansion-Tank-17-13-7-787-039.html",
    ),
    FluidLeak(
        part = "Power steering hoses at the reservoir",
        fluid = LeakingFluid.PowerSteeringFluid,
        cars = E46_SIXES,
        look = POWER_STEERING_RESERVOIR_HOSES,
        guide = null,
        source = "https://www.bimmerworld.com/Suspension-Steering/Steering-Components/BMW-Power-Steering-Hose-from-Reservoir-to-Cooler-E46-323i-325i-328i-330i-Rein.html",
    ),
    FluidLeak(
        part = "Power steering hoses at the reservoir",
        fluid = LeakingFluid.PowerSteeringFluid,
        cars = E46_M3,
        look = POWER_STEERING_RESERVOIR_HOSES,
        guide = null,
        source = "https://www.bimmerworld.com/Suspension-Steering/Rein-Power-Steering-Return-Hose-32412282353.html",
    ),
    FluidLeak(
        part = "Torque converter seal on the GM automatic",
        fluid = LeakingFluid.TransmissionFluid,
        cars = E46_SIXES.madeIn(1999..2001),
        look = "On an automatic built up to July 2001, look at the bottom of the car where the engine meets the transmission. Fluid that drips there can come from this seal, and a shop has to take the transmission out to fix it.",
        guide = null,
        source = "https://charm.li/BMW/2001/330i%20Sedan%20%28E46%29%20L6-3.0L%20%28M54%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/A%2FT%20-%20Hard%20Shifts%2FLeak%20at%20Torque%20Converter%20Seal/",
    ),
)
