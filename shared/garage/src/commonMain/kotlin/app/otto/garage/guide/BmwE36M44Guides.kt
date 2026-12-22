package app.otto.garage.guide

import app.otto.garage.playbook.M44_FOURS

internal val BMW_E36_M44_GUIDES = listOf(
    RepairGuide(
        id = "m44-water-pump-thermostat",
        title = "Water pump and thermostat on the 1.9 liter four",
        cars = M44_FOURS,
        signs = "On the 1.9 liter four, the engine runs hot, the coolant level drops, coolant drips from the front of the engine, or the heater " +
            "goes cold. The plastic coolant tank and radiator ends crack with age, and an old hose can burst without warning.",
        difficulty = Difficulty.Moderate,
        time = "Plan a day the first time",
        tools = listOf(
            "Socket set and a torque wrench that reads low values",
            "Fan nut wrench and a pulley holder, made for BMW fans",
            "Two M6 bolts, to push the pump out",
            "Screwdriver for the hose clamps and the drain plug",
            "Ramps or jack stands",
            "Drain pan, and a plastic bag to cover the alternator",
        ),
        parts = listOf(
            "Water pump with a new sealing ring",
            "Thermostat. On this engine it comes as one piece with its housing, with a new sealing ring",
            "New seals for the radiator and engine block drain plugs",
            "Coolant hoses, and the drive belt if it is worn or has coolant or oil on it",
            "BMW coolant and distilled water, mixed before you pour. BMW says that coolant poured in unmixed damages the water pump",
        ),
        steps = listOf(
            "Start with the engine fully cold. Put the front of the car on ramps or jack stands, and open the cap on the coolant tank.",
            "Cover the alternator with plastic. If a plastic panel under the nose is in the way, take it off. Drain the radiator at the plug at its bottom, and the engine at the plug on the block. Catch all of the coolant.",
            "Unplug the airflow sensor and the intake air temperature sensor. Take off the intake hose, the upper half of the air filter box, and the air intake pipe behind the right headlight.",
            "Hold the water pump pulley still and undo the big fan nut. It has a left-hand thread, so turn it clockwise to loosen it. Lift the fan out.",
            "Pull out the plastic rivet on each side of the fan shroud, and lift the shroud out.",
            "Loosen the pulley bolts while the belt still holds the pulley. If you reuse the belt, mark which way it runs. Take the dust cap off " +
                "the tensioner pulley. Put a wrench on the bolt under it only to push the tensioner back, slip the belt off, and remove the water pump pulley.",
            "Undo the pump bolts. Turn the two M6 bolts into the threaded holes in the pump, a little on each side, so that they push it out straight.",
            "Take the hoses off the thermostat housing, and undo its four bolts. Replace the whole housing, because BMW replaces the thermostat and housing only as one piece.",
            "Clean the sealing faces. Fit the new pump and the new thermostat housing with new sealing rings. Tighten their small M6 bolts to 10 newton " +
                "meters. For the pump, BMW gives 15 for M7 bolts and 22 for M8 bolts.",
            "Refit both drain plugs with new seals. BMW gives 2.5 newton meters for the plastic radiator plug and 25 for the block plug. Push each hose on until it clicks or seats, and refit the clamps.",
            "Refit the pulley, the belt in its old direction, the shroud, the fan, and the air intake parts. Turn the fan nut counterclockwise to tighten it.",
            "Switch the ignition on with the engine off. Set the heater to its hottest and its fan to low. If the coolant tank is part of the radiator, open the vent " +
                "screw on the tank. If the tank is separate, there is no screw to open, because it vents itself.",
            "Fill the tank slowly, right to the top. If you opened a vent screw, wait until coolant comes out of it without bubbles, then close it. Put the cap on, let the engine warm up, and watch the gauge.",
            "Let the engine go fully cold. Set the level at the mark on the tank, and look for leaks.",
        ),
        cautions = listOf(
            "Never open the cap or the vent screw on a hot engine. The coolant can scald you.",
            "If you go under the car, it must sit on ramps or jack stands. Never work under it on a jack alone.",
            "The belt tensioner is under high spring pressure. Keep your fingers clear. Never loosen the bolt in its pulley. BMW locks that bolt in place, and it has a left-hand thread. If the bolt itself starts to turn, stop.",
            "If the gauge climbs past the middle, switch the engine off at once. Air may be trapped.",
            "Coolant is poisonous to pets and children. Do not pour the old coolant back in.",
        ),
        source = "https://charm.li/BMW/1997/318i%20%28E36%29%20L4-1895cc%201.9L%20DOHC%20%28M44%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Water%20Pump/Service%20and%20Repair/",
    ),
    RepairGuide(
        id = "m44-valve-cover-gasket",
        title = "Valve cover gasket on the 1.9 liter four",
        cars = M44_FOURS,
        signs = "On the 1.9 liter four, the valve cover gasket hardens and weeps. Oil runs down the engine, spots appear under the car, the oil " +
            "level drops between changes, or oil gets into the spark plug wells.",
        difficulty = Difficulty.Moderate,
        time = "Plan an afternoon",
        tools = listOf(
            "Socket set with extensions",
            "Torque wrench that reads low values",
            "Wide flathead screwdriver",
            "Plastic scraper and clean rags",
        ),
        parts = listOf(
            "Valve cover gasket for the 1.9 liter M44 engine",
            "Sealing ring for the oil spray pipe under the cover",
            "Rubber mounts for the cover bolts, if the old ones are hard",
            "Drei Bond 1209 sealant, or an equal one",
        ),
        steps = listOf(
            "Let the engine go cold and switch the ignition off. Have the radio code ready. Disconnect the battery, the negative cable first.",
            "If the battery sits in the engine bay, take it out with its bracket. Unbolt the ignition coil from the top of the strut tower. Loosen the wiring duct at the firewall and lift it out of the way.",
            "Give the two screws on the plastic cover a quarter turn, and lift it off. Take a photo of the spark plug leads, then pull them off the plugs and lift them out with their duct.",
            "Pull the breather hose off the valve cover.",
            "Undo the 15 cover bolts. Two of them are in the middle channel. Keep the bolt, washer, and rubber mount of each one together and in that order.",
            "Lift the cover off. Clean the old gasket and sealant off both faces without scratching them.",
            "Find the oil feed of the spray pipe under the cover. Replace its sealing ring, and seat the new ring on the feed before the cover goes on.",
            "Fit the new gasket into the cover. Put a thin film of sealant on the two joints at the front, where the timing cover meets the head, and a thin, even bead where the half-moon cutouts at the back meet the flat edge.",
            "Set the cover on. Look at the back of the head, and make sure that the gasket has not slipped there.",
            "Start every bolt by hand until all of them touch. Then tighten them crosswise from the middle outward. BMW gives 10 newton meters for M6 bolts and 15 for M7 bolts.",
            "Push each lead on until it snaps, in the same order as before. Refit the hose, duct, coil, cover, and battery.",
            "Give the sealant the time that its tube asks for. Then run the engine and look for leaks.",
        ),
        cautions = listOf(
            "Never touch the ignition coil or the leads with the ignition on. BMW warns that the voltage there can kill.",
            "Tighten the bolts only to the value. They are small, and the cover sits on rubber mounts, so more force does not seal it better.",
            "Keep old gasket pieces and dirt out of the open engine.",
        ),
        source = "https://charm.li/BMW/1997/318i%20%28E36%29%20L4-1895cc%201.9L%20DOHC%20%28M44%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Cylinder%20Head%20Assembly/Valve%20Cover/Service%20and%20Repair/",
    ),
    RepairGuide(
        id = "m44-spark-plugs",
        title = "Spark plugs on the 1.9 liter four",
        cars = M44_FOURS,
        signs = "On the 1.9 liter four, worn plugs or leads, or oil in the plug wells, cause a rough idle, a stumble under load, or the misfire codes P0300 to P0304.",
        difficulty = Difficulty.Easy,
        time = "About an hour",
        tools = listOf(
            "Spark plug socket with a rubber insert, and an extension",
            "Torque wrench",
            "Wide flathead screwdriver",
            "Paper towels",
        ),
        parts = listOf(
            "Four spark plugs of the type listed for your car",
            "Spark plug leads, if the old ones are cracked or burned",
            "Valve cover gasket, if you find oil in the plug wells",
        ),
        steps = listOf(
            "Let the engine go cold. Switch the ignition off and take the key out.",
            "Give the two screws on the plastic cover a quarter turn, and lift the cover off the spark plug leads.",
            "Take a photo of how the leads run and which cylinder each one goes to.",
            "Pull each lead off by its connector, not by the cable.",
            "Look down the wells. If there is oil or dirt in one, clean it out before you loosen the plug.",
            "Remove the old plugs, and keep them in order. Light brown and dry is good. A wet, oily, or white plug points to a problem in that cylinder.",
            "Do not change the gap on the new plugs, because BMW lists it as not adjustable. Start each plug by hand with clean, dry threads. Tighten it to 30 newton meters, give or take 3, which is about 22 foot-pounds.",
            "Push each lead on until you hear it snap, on the same plug as before. Refit the cover.",
            "Start the engine. It should idle smoothly.",
        ),
        cautions = listOf(
            "Never touch the ignition coil or the leads with the ignition on. BMW warns that the voltage there can kill.",
            "The cylinder head is aluminum. A cross-threaded plug damages it.",
            "Two swapped leads make the engine misfire. Do one cylinder at a time if you are unsure.",
        ),
        source = "https://charm.li/BMW/1997/318i%20%28E36%29%20L4-1895cc%201.9L%20DOHC%20%28M44%29/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Spark%20Plug/Service%20and%20Repair/",
    ),
)
