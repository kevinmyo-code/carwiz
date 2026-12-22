package app.otto.garage.guide

import app.otto.garage.playbook.miata

private const val FOUR_STANDS = "Never get under the car on a jack alone. Put jack stands under all four corners, so the car sits level."

private const val HOT_OIL = "The oil and the exhaust are hot after a drive. Let the car cool until you can touch them."

private const val SIGNS = "Shifts that are stiff or notchy, a whine from the rear, oil of unknown age, or a car driven on track. "

private const val RAISE_LEVEL = "Raise the car, set it level on four jack stands, and rock it to check that it is steady."

private const val GEARBOX_FILL_FIRST =
    "Find the fill plug on the side of the gearbox and open it first. If it will not come loose, stop. You could not refill the gearbox after draining it."

private const val DIFFERENTIAL_FILL_FIRST = "Move to the differential at the rear. Open its fill plug first, then its drain plug, and let the oil run out."

private const val LAST_CHECK = "Lower the car, take a short drive, and look for drips at all four plugs."

private val GEAR_OIL_TOOLS = listOf(
    "Floor jack and 4 jack stands",
    "Metric sockets and wrenches that fit the plugs",
    "Torque wrench",
    "Drain pan that holds 4 quarts",
    "Fluid pump or a long hose and funnel",
    "Gloves and safety glasses",
)

internal val MIATA_GEAR_OIL_GUIDES = listOf(
    RepairGuide(
        id = "miata-gear-oil-1990-1997",
        title = "Gearbox and differential oil, 1990 to 1997",
        cars = listOf(miata(1990..1997)),
        signs = SIGNS + "This is for the 5-speed manual. An automatic takes other fluid.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = GEAR_OIL_TOOLS,
        parts = listOf(
            "2 liters of 75W-90 gear oil marked GL-4 or GL-5, for the gearbox",
            "1 liter of 90 weight GL-5 gear oil, for the differential",
            "New washers for the drain plugs",
            "Thread sealant for the gearbox fill plug",
        ),
        steps = listOf(
            RAISE_LEVEL,
            GEARBOX_FILL_FIRST,
            "Put the pan under the gearbox, open the drain plug at the bottom, and let it drain. Fine gray paste on the plug is normal wear. Chips of metal are not.",
            "Fit the drain plug with a new washer and tighten it to 29 to 43 foot pounds.",
            "Pump in the gearbox oil until it reaches the bottom edge of the fill hole. That is about 2 liters.",
            "Put sealant on the threads of the fill plug and tighten it to 19 to 28 foot pounds.",
            DIFFERENTIAL_FILL_FIRST,
            "Fit the drain plug with a new washer. On a 1.8 car, tighten it to 29 to 39 foot pounds. On a 1.6 car, use the factory torque.",
            "Pump in GL-5 oil up to the edge of the fill hole. That is about 0.7 liters on a 1.6 car and 1 liter on a 1.8. Refit the fill plug, at 29 to 39 foot pounds on a 1.8 car and at the factory torque on a 1.6.",
            LAST_CHECK,
        ),
        cautions = listOf(
            FOUR_STANDS,
            HOT_OIL,
            "The differential needs GL-5. Do not put GL-4 oil in it.",
            "Gear oil is slippery and smells. Wipe up spills, and take the old oil to a recycling point.",
        ),
        source = "https://charm.li/Mazda/1994/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Maintenance/Fluids/Fluid%20-%20M%2FT/Service%20and%20Repair/",
    ),
    RepairGuide(
        id = "miata-gear-oil-1999-2005",
        title = "Gearbox and differential oil, 1999 to 2005",
        cars = listOf(miata(1999..2005)),
        signs = SIGNS + "This is for the manual gearboxes. On the 6-speed, one wrong bolt on the side drops a lever inside, and then the gearbox has to come out.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = GEAR_OIL_TOOLS,
        parts = listOf(
            "2 liters of 75W-90 gear oil marked GL-4, for the gearbox",
            "1 liter of 90 weight GL-5 gear oil, for the differential",
            "New washers for the plugs",
            "Thread sealant for the fill plug of the 5-speed",
        ),
        steps = listOf(
            "Count the gears on the shift knob. The 5-speed and the 6-speed have different plugs and take different amounts.",
            RAISE_LEVEL,
            "On the 6-speed, use only the two big plugs that take a 24 millimeter socket. Never touch the 8 millimeter hex on the other side. It holds the lever for fifth and reverse.",
            GEARBOX_FILL_FIRST,
            "Put the pan under the gearbox, open the drain plug, and let it drain. Fine gray paste on the plug is normal wear. Chips of metal are not.",
            "Fit the drain plug with a new washer. Tighten it to 29 to 43 foot pounds on the 5-speed, or 20 to 35 on the 6-speed.",
            "Pump in the gearbox oil until it reaches the bottom edge of the fill hole. That is about 2 liters on the 5-speed and 1.8 on the 6-speed.",
            "On the 5-speed, put sealant on the threads of the fill plug and tighten it to 19 to 28 foot pounds. On the 6-speed, use a new washer and 20 to 35 foot pounds.",
            DIFFERENTIAL_FILL_FIRST,
            "Fit the drain plug with a new washer and tighten it to 29 to 39 foot pounds.",
            "Pump in GL-5 oil up to the edge of the fill hole. That is about 1 liter, or 0.8 on the Mazdaspeed turbo. Tighten the fill plug to 29 to 39 foot pounds.",
            LAST_CHECK,
        ),
        cautions = listOf(
            FOUR_STANDS,
            HOT_OIL,
            "Mazda's 2005 manual allows only GL-4 in the 6-speed. The differential needs GL-5. Do not mix the two up.",
            "If the 6-speed will not go into fifth or reverse after an oil change, someone may have taken out the wrong bolt. Do not force the lever. A shop has to take the gearbox out.",
        ),
        source = "https://charm.li/Mazda/1999/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/M%2FT%20-%20Won%27t%20Shift%20Into%205th%20or%20Reverse%20gears/",
    ),
    RepairGuide(
        id = "mx5-nc-gear-oil",
        title = "Gearbox and differential oil, 2006 to 2012",
        cars = listOf(miata(2006..2012)),
        signs = SIGNS + "This is for the manual gearboxes, and the 5-speed and the 6-speed take different oil.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = GEAR_OIL_TOOLS,
        parts = listOf(
            "75W-90 gear oil for the gearbox: 2.1 liters of GL-4 for the 6-speed, or 2 liters of GL-4 or GL-5 for the 5-speed",
            "1 liter of 75W-90 or 80W-90 GL-5 gear oil, for the differential",
            "New washers for the plugs",
            "For the 5-speed, a new fill plug and thread sealant",
        ),
        steps = listOf(
            "Count the gears on the shift knob. The 6-speed takes GL-4 oil only, and the 5-speed takes GL-4 or GL-5.",
            RAISE_LEVEL,
            GEARBOX_FILL_FIRST,
            "Put the pan under the gearbox, open the drain plug, and let it drain. Fine gray paste on the plug is normal wear. Chips of metal are not.",
            "Fit the drain plug with a new washer, and add sealant on the 5-speed. Tighten it to 29 to 42 foot pounds on the 5-speed, or 30 to 43 on the 6-speed.",
            "Pump in the gearbox oil until it is near the edge of the fill hole.",
            "On the 5-speed, fit a new fill plug at 19 to 28 foot pounds. On the 6-speed, refit the plug with a new washer at 30 to 43.",
            DIFFERENTIAL_FILL_FIRST,
            "Fit the drain plug with a new washer and tighten it to 29 to 39 foot pounds.",
            "Pump in GL-5 oil up to the edge of the fill hole. That is 0.6 to 0.8 liters. Fit the fill plug with a new washer at 29 to 39 foot pounds.",
            LAST_CHECK,
        ),
        cautions = listOf(
            FOUR_STANDS,
            HOT_OIL,
            "Never put GL-5 oil in the 6-speed, and never put GL-4 in the differential.",
            "On a 2006 car, the factory oil in the differential can sit about 12 millimeters below the fill hole. Mazda says that is not a leak.",
        ),
        source = "https://charm.li/Mazda/2006/MX-5%20Miata%20L4-2.0L/Repair%20and%20Diagnosis/Maintenance/Fluids/Fluid%20-%20M%2FT/Service%20and%20Repair/Transmission%20Oil%20Replacement%20%5BP66M-D%2C%206%20spd.%5D/",
    ),
)
