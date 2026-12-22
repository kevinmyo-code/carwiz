package app.otto.garage.guide

import app.otto.garage.playbook.ZC31S

private const val FACTORY_MANUAL = "https://swifttribe.net/wp-content/uploads/2018/02/RS416_Swift_Manual.pdf"

internal val ZC31S_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "swift-sport-zc31s-spark-plugs",
        title = "Spark plugs on the first 1.6 Swift Sport",
        cars = ZC31S,
        signs = "A misfire, a rough idle, or plugs past their due date. Suzuki asks for new iridium plugs every 60,000 kilometers or 4 years, " +
            "and every 30,000 kilometers in hard use. The two coils come off in this job, so swap a suspect one while you are there.",
        difficulty = Difficulty.Easy,
        time = "About 1 hour",
        tools = listOf(
            "Spark plug socket with an extension",
            "Metric socket set",
            "Torque wrench",
            "Screwdriver",
            "Compressed air",
        ),
        parts = listOf("4 iridium spark plugs, NGK IFR6J11 or their equal"),
        steps = listOf(
            "Let the engine cool, then disconnect the negative battery cable.",
            "Lift off the engine cover. Take the wires and hoses off the air flow sensor and the purge valve on the air cleaner. Remove the " +
                "air cleaner with its intake pipe, then the upper cover. Cover the open intake with a clean cloth.",
            "Take a photo of the two coils and the two short plug leads. Each coil also feeds a second cylinder through its lead.",
            "Pull each lead off by its cap, never by the wire. Unplug the coils, remove their bolts, and pull the coils straight up.",
            "Look down each plug well. Oil in a well means that the seals under the engine's valve cover leak, and the oil can cause a misfire.",
            "Blow out any dirt, then unscrew the old plugs.",
            "Check that each new plug says 1.0 to 1.1 millimeters for its gap. Do not bend or clean an iridium tip.",
            "Start each new plug by hand, then tighten it to 25 newton meters, about 18 foot pounds.",
            "Refit the coils, tighten their bolts to 10 newton meters, and push the plugs and leads on until they seat.",
            "Take the cloth out. Refit the upper cover and the air cleaner with its wires and hoses, then the engine cover and the battery cable.",
            "Turn the key on for at least 5 seconds without starting the engine, so the throttle can find its rest position again.",
            "Start the engine and listen for a smooth idle.",
        ),
        cautions = listOf(
            "Work on a cold engine. Hot aluminum threads strip easily.",
            "If a plug feels stiff from the first turn, stop and start it again by hand. It is cross threaded.",
        ),
        source = FACTORY_MANUAL,
    ),
    RepairGuide(
        id = "swift-sport-zc31s-valve-clearance",
        title = "Check the valve clearance on the first 1.6 Swift Sport",
        cars = ZC31S,
        signs = "A ticking top end, or no record of a valve clearance check. Suzuki asks for a check every 30,000 kilometers or 2 years.",
        difficulty = Difficulty.Hard,
        time = "Half a day to check, longer to adjust",
        tools = listOf(
            "Feeler gauges from 0.15 to 0.35 millimeters",
            "17 millimeter wrench",
            "Metric socket set",
            "Torque wrench that reads 3 newton meters",
        ),
        parts = listOf(
            "Valve cover gasket and spark plug hole gaskets",
            "Suzuki Bond 1207F sealant or its equal",
            "Valve shims, only if a gap is out of range",
        ),
        steps = listOf(
            "Let the engine sit until it is fully cold, at 15 to 25 degrees Celsius. Disconnect the negative battery cable.",
            "Lift off the engine cover. Take the wires and hoses off the air flow sensor and the purge valve on the air cleaner. Remove the " +
                "air cleaner, the upper cover, and the coils with their leads. Pull out the dipstick.",
            "Unclip the wiring from the valve cover and take the PCV hose and the breather hose off it. Then remove the cover bolts and lift " +
                "the cover off.",
            "Turn the crankshaft pulley clockwise with the 17 millimeter wrench until a cam lobe points straight away from its valve. If you " +
                "cannot reach the pulley from above, take the panel under the right side of the engine off.",
            "Slide a feeler gauge between the lobe and the shim. The right gauge moves with a light drag. Write the gap down.",
            "The intake range is 0.18 to 0.22 millimeters. The exhaust range is 0.28 to 0.32.",
            "Keep turning clockwise and measure all sixteen valves.",
            "If a gap is out of range, stop here, or have a workshop change the shim with Suzuki's tappet holder tool.",
            "Clean the old sealant off. Fit the new gaskets. Put sealant on the four half-round corners of the cover gasket and where the " +
                "timing chain cover meets the head.",
            "Refit the cover. Tighten all its bolts in order to 3 newton meters, then to 5, then to 8.",
            "Refit the hoses, the wiring, the dipstick, the coils, the covers, the air cleaner, and the battery cable.",
            "Turn the key on for at least 5 seconds without starting the engine. Then start it and look for oil leaks.",
        ),
        cautions = listOf(
            "Keep the key off and the battery disconnected while your hands are near the belts and the cams.",
            "Never put a hand between a camshaft and a tappet.",
            "Do not let anything fall into the open engine.",
        ),
        source = FACTORY_MANUAL,
    ),
    RepairGuide(
        id = "swift-sport-zc31s-drive-belts",
        title = "Drive belts on the first 1.6 Swift Sport",
        cars = ZC31S,
        signs = "A squeal on a cold start or with the air conditioning on, a cracked or shiny belt, a battery light, or an engine that runs hot. " +
            "This belt turns the water pump as well as the alternator. Suzuki asks for a check every 45,000 kilometers and a new belt every 90,000.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("Metric socket set", "Torque wrench", "Ruler"),
        parts = listOf("Water pump and alternator belt", "Air conditioning compressor belt, if the car has one"),
        steps = listOf(
            "Switch the engine off, let it cool, and disconnect the negative battery cable.",
            "The air conditioning belt is on the outside, so it comes off first. Loosen the nut on its tension pulley, back off the adjusting " +
                "bolt, and slip the belt off.",
            "Loosen the alternator's bracket bolt, its pivot bolt, and its adjusting bolt. Move the alternator in and take the belt off.",
            "Spin the pulleys by hand. Have a rough or wobbly one fixed before the new belt goes on.",
            "Fit the new alternator belt in the grooves. Set it with the adjusting bolt so that a firm 10 kilogram push in the middle moves it " +
                "3.5 to 4 millimeters. For a used belt, aim for 4.5 to 5.5.",
            "Tighten the bracket bolt to 25 newton meters and the pivot bolt to 50.",
            "Turn the crankshaft pulley two full turns clockwise and measure again. Then tighten the adjusting bolt to 7 newton meters.",
            "Fit the air conditioning belt the same way. Set a new one to move 6 to 7 millimeters, and a used one 7 to 8.",
            "Tighten the tension pulley nut, turn the crankshaft once, and measure again.",
            "Reconnect the battery. Turn the key on for at least 5 seconds without starting the engine.",
            "Start the engine and listen for a squeal. Check that the battery light goes out.",
        ),
        cautions = listOf(
            "Never put a hand or a tool near the belts with the battery connected. A turning belt takes fingers.",
            "Do not set a belt too tight. It wears out the water pump and alternator bearings.",
            "Without this belt the water pump stops. If it breaks on the road, stop the engine and have the car towed.",
        ),
        source = FACTORY_MANUAL,
    ),
    RepairGuide(
        id = "swift-sport-zc31s-coolant-change",
        title = "Coolant change on the first 1.6 Swift Sport",
        cars = ZC31S,
        signs = "Coolant that is rusty, muddy, or older than 3 years. Suzuki asks for a change every 45,000 kilometers or 3 years with its " +
            "standard coolant.",
        difficulty = Difficulty.Moderate,
        time = "2 to 3 hours, mostly waiting for the engine to cool",
        tools = listOf(
            "Drain pan that holds 7 liters",
            "Funnel",
            "Screwdriver or pliers for the drain plug",
            "Coolant tester",
            "Gloves and eye protection",
        ),
        parts = listOf(
            "Ethylene glycol coolant made for aluminum engines, enough for 6.2 liters at a half and half mix",
            "Distilled water",
        ),
        steps = listOf(
            "Let the engine go fully cold. Turn the radiator cap slowly to its first stop, wait for any hiss to end, then press it down and " +
                "turn it off.",
            "Put the pan under the radiator, open the drain plug at the bottom, and let the coolant run out.",
            "Close the drain plug and fill the radiator with water. Run the engine until the upper radiator hose is hot, then switch it off.",
            "Let the engine cool again and drain it. Repeat until the water runs almost clear.",
            "Take the overflow bottle off, wash it out, and refit it.",
            "Close the drain plug tightly. Fill the overflow bottle to the Full line with a half and half mix of coolant and distilled water.",
            "Fill the radiator to the bottom of its neck. Fit the cap so that its ears line up with the radiator.",
            "Run the engine at idle until the radiator fan comes on, then switch it off.",
            "Wait until the engine is cold, open the cap, and top the radiator up. Repeat the run and the top up until the level stays put.",
            "With the engine cold, test the coolant in the radiator. It should protect to minus 36 degrees Celsius. Flush water that stayed in " +
                "the engine can make it weak. If it is, drain some and add undiluted coolant, then run the engine and test again.",
            "Check the drain plug and the hoses for drips, and check the overflow bottle again after the next drive.",
        ),
        cautions = listOf(
            "Never open the radiator cap on a hot engine. Boiling coolant can spray out.",
            "The fan can start by itself with the key on. Keep your hands and sleeves clear.",
            "Coolant is poison and tastes sweet. Keep pets and children away, and take the old coolant to a recycling point.",
        ),
        source = FACTORY_MANUAL,
    ),
    RepairGuide(
        id = "swift-sport-zc31s-gearbox-oil",
        title = "Manual gearbox oil on the first 1.6 Swift Sport",
        cars = ZC31S,
        signs = "Stiff or notchy shifts, a gear that grinds, or oil older than 3 years. Low or wrong oil is on Suzuki's list for hard shifting, " +
            "next to the shift cables, the clutch, and worn synchro rings. New oil does not mend a worn synchro. This is for the " +
            "five-speed manual only.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf(
            "Floor jack and four jack stands",
            "Metric sockets and hex bits",
            "Torque wrench",
            "Drain pan",
            "Funnel with a long hose, or a fluid pump",
        ),
        parts = listOf("2.0 liters of API GL-4 75W-90 gear oil", "Thread sealant, Suzuki Bond 1217G or its equal"),
        steps = listOf(
            "Raise the car and support it level on four jack stands. The oil level is only right when the car is level.",
            "Find the filler plug on the side of the gearbox and loosen it first. If it will not move, stop here, with the old oil still in.",
            "Put the pan under the gearbox, remove the drain plug, and let the oil run out.",
            "Look at the oil. Fine gray paste is normal wear. Chips or pieces of metal mean that a gearbox shop should look at it.",
            "Clean the drain plug, put sealant on its thread, and tighten it to 21 newton meters, about 15 foot pounds.",
            "Fill slowly through the filler hole until oil reaches the bottom edge of the hole. That takes about 2.0 liters.",
            "Put sealant on the filler plug's thread and tighten it to 21 newton meters.",
            "Wipe everything clean, lower the car, and drive it. Then look for drips.",
        ),
        cautions = listOf(
            "Never get under the car on a jack alone. Use jack stands on level ground.",
            "Oil that is fresh from a drive can burn you. Let it cool until it is only warm.",
            "Use a GL-4 oil, as Suzuki asks.",
        ),
        source = FACTORY_MANUAL,
    ),
)
