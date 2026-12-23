package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch

internal val PENTASTAR_JEEPS = listOf(
    CarMatch("Jeep", setOf("Wrangler", "Wrangler Unlimited"), 2012..2018, liters = 3.6),
    CarMatch("Jeep", setOf("Grand Cherokee"), 2011..2021, liters = 3.6),
)

internal val JEEP_REPAIR_GUIDES = JEEP_XJ_REPAIR_GUIDES + JEEP_XJ_ENGINE_GUIDES + JEEP_XJ_SENSOR_GUIDES + JEEP_XJ_CHASSIS_GUIDES + listOf(
    RepairGuide(
        id = "pentastar-oil-filter-housing",
        title = "Oil filter housing and oil cooler",
        cars = PENTASTAR_JEEPS,
        signs = "The 3.6 Pentastar's plastic oil filter housing cracks or its seals fail with heat, so oil or coolant leaks into " +
            "the valley between the cylinder banks and down the back of the engine, and the oil or coolant level drops.",
        difficulty = Difficulty.Hard,
        time = "4 to 9 hours",
        tools = listOf(
            "Metric sockets, including 10 millimeter, with extensions and a ratchet",
            "Hose clamp pliers",
            "Torque wrench",
            "Bright flashlight",
            "Drain pans for oil and coolant",
        ),
        parts = listOf(
            "Oil filter housing with new O-rings, ordered by VIN. The Dorman aluminum 926-876 is for 2014 and later engines",
            "Or the seal kit alone, Mopar 68191356, if the housing is not cracked. On 2014 engines, Chrysler replaces the housing",
            "Upper and lower intake manifold gaskets",
            "Oil filter of the style that fits the housing: Mopar 68079744 for 2011 to 2013, 68191349 for 2014 and later",
            "Oil, and Mopar coolant for the year: HOAT for 2011 and 2012, OAT for 2013 and later",
        ),
        steps = listOf(
            "Confirm the leak first. Shine a bright light into the valley under the intake and look for wet oil or coolant around the housing.",
            "With the engine cold and the battery still connected, relieve the fuel pressure. Take off the fuel cap, cut power to the fuel pump at its relay or its connector, start the engine and let it stall, crank it once more, and switch off.",
            "Disconnect the battery, remove the engine cover, and remove the intake tube to the throttle body.",
            "Drain the coolant, and take a photo of every connector and hose before you unplug it.",
            "Unplug the electrical connectors and vacuum lines on the upper intake, remove its bolts and support brackets, and lift it off.",
            "Hold a rag under the fuel line fitting and disconnect it, then unplug the injectors. Leave the fuel rails and injectors on the lower intake.",
            "Remove the lower intake with the rails attached, and cover the open intake ports with clean rags.",
            "Unplug the sensors, disconnect the hoses, unbolt the housing, and lift it out.",
            "Move the sensors and the oil cooler to the new housing using the new O-rings, and clean the area underneath.",
            "Bolt the housing down. Tighten its five bolts to 12 newton meters, about 9 foot pounds, in the numbered order on the part's instruction sheet.",
            "Refit the lower intake with new gaskets, then the upper intake, and reconnect everything from your photos.",
            "Fit the right oil filter, top up the oil, refill the coolant, and bleed the air out.",
            "Start the engine and check for leaks at the housing and the fuel line.",
        ),
        cautions = listOf(
            "Gasoline sprays out if you open the fuel line under pressure. Relieve the pressure before the battery comes off, and keep sparks and flames away.",
            "Never mix HOAT and OAT coolant. The mix corrodes the engine and leaves debris in the coolant. If they were mixed, flush the system.",
            "Do not let anything fall into the open intake ports.",
            "The two oil filter styles do not swap. The wrong one ruins the engine.",
            "Early 2011 to 2013 engines have a housing with a bypass valve, and some aftermarket housings do not fit them. Check fitment for your year.",
            "Bleed the cooling system fully. Trapped air causes overheating and no cabin heat.",
            "This is a long job with the intake off. If you are not comfortable with that, a shop is the better choice.",
        ),
        source = "https://8020automotive.com/chrysler-3-2-and-3-6-pentastar-oil-filter-housing-problem-guide/",
    ),
)
