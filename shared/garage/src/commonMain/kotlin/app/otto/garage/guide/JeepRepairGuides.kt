package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch

internal val JEEP_REPAIR_GUIDES = JEEP_XJ_REPAIR_GUIDES + listOf(
    RepairGuide(
        id = "pentastar-oil-filter-housing",
        title = "Oil filter housing and oil cooler",
        cars = listOf(
            CarMatch("Jeep", setOf("Wrangler"), 2012..2018, liters = 3.6),
            CarMatch("Jeep", setOf("Grand Cherokee"), 2011..2021, liters = 3.6),
        ),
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
            "Oil filter housing, such as the Dorman aluminum 926-959 or 926-876, with new O-rings",
            "Upper and lower intake manifold gaskets",
            "Oil filter of the style that fits the new housing",
            "Oil and Mopar-spec coolant",
        ),
        steps = listOf(
            "Confirm the leak first. Shine a bright light into the valley under the intake and look for wet oil or coolant around the housing.",
            "With the engine cold, disconnect the battery, remove the engine cover, and remove the intake tube to the throttle body.",
            "Drain the coolant, and take a photo of every connector and hose before you unplug it.",
            "Unplug the electrical connectors and vacuum lines on the upper intake, remove its bolts and support brackets, and lift it off.",
            "Disconnect the fuel line and the injector connectors. Leave the fuel rails and injectors on the lower intake.",
            "Remove the lower intake with the rails attached, and cover the open intake ports with clean rags.",
            "Unplug the sensors, disconnect the hoses, unbolt the housing, and lift it out.",
            "Move the sensors and the oil cooler to the new housing using the new O-rings, and clean the area underneath.",
            "Bolt the new housing down and tighten it to the factory torque in a cross pattern.",
            "Refit the lower intake with new gaskets, then the upper intake, and reconnect everything from your photos.",
            "Fit the right oil filter, top up the oil, refill the coolant, and bleed the air out.",
            "Start the engine and check for leaks at the housing and the fuel line.",
        ),
        cautions = listOf(
            "Relieve fuel pressure before you open the fuel line, and keep sparks and flames away.",
            "Do not let anything fall into the open intake ports.",
            "Some housings need a different oil filter style. The wrong filter can leave the engine with no oil pressure.",
            "Early 2011 to 2013 engines have a housing with a bypass valve, and some aftermarket housings do not fit them. Check fitment for your year.",
            "Bleed the cooling system fully. Trapped air causes overheating and no cabin heat.",
            "This is a long job with the intake off. If you are not comfortable with that, a shop is the better choice.",
        ),
        source = "https://8020automotive.com/chrysler-3-2-and-3-6-pentastar-oil-filter-housing-problem-guide/",
    ),
)
