package app.otto.garage.guide

import app.otto.garage.playbook.E46_M54
import app.otto.garage.playbook.E46_SIXES

internal val BMW_E46_SERVICE_GUIDES = listOf(
    RepairGuide(
        id = "e46-cooling-overhaul",
        title = "Cooling system overhaul",
        cars = E46_M54,
        signs = "On the E46, the plastic expansion tank turns brittle with age and cracks, and other cooling parts wear out, so " +
            "the coolant level drops, you smell coolant, or the temperature climbs.",
        difficulty = Difficulty.Moderate,
        time = "Plan most of a day",
        tools = listOf(
            "32 millimeter fan wrench and a pulley holder, if the car has a belt-driven fan",
            "Socket set and a torque wrench",
            "Hose clamp tools",
            "Two M6 screws, to push the pump out",
            "Jack stands or ramps",
            "Drain pan, and a plastic bag to cover the alternator",
        ),
        parts = listOf(
            "Water pump with a new O-ring",
            "Thermostat, which comes as one piece with its housing, and a new seal",
            "Expansion tank and cap",
            "Upper and lower radiator hoses",
            "New sealing rings for both drain plugs",
            "Eight new large bolts for the reinforcement plate, if your car has one",
            "BMW coolant and distilled water, mixed half and half before you pour. BMW says that coolant poured in unmixed damages the water pump",
        ),
        steps = listOf(
            "Start only with the engine fully cold, the ignition off, and the key out. Set the front on jack stands or ramps, and " +
                "open the expansion tank cap. Remove the front underbody panel, then the reinforcement plate, if there is one. Keep " +
                "any washers you find above its rear bolts.",
            "Cover the alternator with plastic. Drain the radiator at its bottom plug, and the engine block at its plug on the exhaust side, by cylinder 2.",
            "If an electric fan sits between the engine and the radiator, unplug it and lift it out with its shroud. If the car has a " +
                "belt-driven fan, remove it and its shroud. The fan nut has a left-hand thread, so turn it clockwise to loosen it.",
            "Remove the drive belt, the pump pulley, and the pump fasteners. Turn two M6 screws into the threaded holes in the pump " +
                "evenly to push it out.",
            "Coat the new O-ring with coolant, fit the pump, and tighten its M6 fasteners to 10 newton meters.",
            "Pull off the thermostat hoses, unplug it, and remove the housing. Fit the new one with a new seal, at 10 newton meters.",
            "Replace the radiator hoses and the expansion tank. Push the lock on each hose end in first, then push the hose on until " +
                "it clicks. The tank comes out with the air filter box removed and its level sensor unplugged. Never put " +
                "anti-seize on its O-rings.",
            "Fit new sealing rings to the drain plugs. BMW gives 2.5 newton meters for the radiator plug and 25 for the block plug. " +
                "Then refit the pulley, belt, and fan, and plug an electric fan back in.",
            "Bolt the reinforcement plate back on, with the washers if you found any. Fit new large bolts, the rear ones first, " +
                "tighten them to 59 newton meters, and turn each one 90 degrees more. The small screws along its front edge only " +
                "need to be snug. Then refit the underbody panel.",
            "To bleed it, open the tank cap and the plastic vent screw by the tank. Switch the ignition on with the engine off, set " +
                "the heater to its hottest, and set the fan on low.",
            "Fill slowly until coolant with no bubbles comes out of the vent screw, and snug the screw lightly. Fill to the maximum " +
                "cold mark and close the cap.",
            "Run the engine until the thermostat opens. Watch the temperature gauge and look for leaks.",
            "Check the level again when the coolant is 30 degrees Celsius or cooler, and top it up.",
        ),
        cautions = listOf(
            "Never open the cap or the vent screw on a hot engine.",
            "Never work under the car on a jack alone. Use jack stands or ramps.",
            "Keep hands and tools away from the fan. The electric fan can start by itself, and can run for 11 minutes after you switch the engine off.",
            "Never drive without the reinforcement plate. BMW says that it can damage the front axle.",
            "On a 2001 car with a manual transmission, ask a dealer about recalls 01V-206 and 02V-138 first. They replace the electric fan for free, because it can fail, overheat the engine, or catch fire.",
            "If the temperature climbs past normal or the heater blows cold, switch the engine off. Air may be trapped. BMW shops now fill a drained system with a vacuum tool for that reason.",
            "If the engine ever overheated badly, tell the shop before anyone takes the cylinder head off. Heat can weaken the head bolt threads in the aluminum block, so BMW checks the bolts first.",
            "The vent screw is plastic. BMW gives it only 2 newton meters.",
            "Coolant is poisonous to pets and children. Catch all of it.",
        ),
        source = "https://workshop-manuals.com/bmw/3_series_e46/330i_m54_sal/2_repair_instructions/17__cooling_system_(m54)/" +
            "0__coolant_checking_cooling_system/6_ra__venting_cooling_system_and_checking_for_leaks_(m54___m56)/",
    ),
    RepairGuide(
        id = "e46-spark-plugs",
        title = "Spark plugs and ignition coils",
        cars = E46_M54,
        signs = "On the M54 engine, worn spark plugs and old coils cause a rough idle, a stumble under load, and misfire codes. " +
            "BMW's interval for the plugs is every 100,000 miles.",
        difficulty = Difficulty.Easy,
        time = "About 1 hour",
        tools = listOf(
            "Thin-wall 16 millimeter spark plug socket",
            "10 millimeter socket",
            "Ratchet and extension",
            "Torque wrench",
        ),
        parts = listOf(
            "Six spark plugs of the type listed for your car, all of the same make, often NGK BKR6EQUP or Bosch FGR7DQP",
            "New coils for any that are cracked or burned",
        ),
        steps = listOf(
            "Switch the ignition off, let the engine cool completely, and pull the engine cover off.",
            "Unlock and unplug all six ignition coils. Note where every ground strap goes.",
            "Remove the 10 millimeter bolts, if your coils have them, and pull the coils straight up. Later coils have no bolts.",
            "Look at each coil and its boot for cracks, burn marks, or oil. Oil usually means that the valve cover gasket leaks. If a new gasket does not stop it, ask a shop about a porous cylinder head, which BMW found on some M54 engines, often at cylinder 2.",
            "Clean any dirt or oil out of a plug well before you loosen its plug.",
            "Remove the old plugs with the 16 millimeter socket, and keep them in order, so you can match a bad one to its cylinder.",
            "Start each new plug by hand, dry, with no anti-seize. BMW gives 30 newton meters, give or take 3, which is about " +
                "22 foot-pounds.",
            "Refit the coils, their plugs, every ground strap, and the engine cover. Then start the engine and check that it idles " +
                "smoothly.",
        ),
        cautions = listOf(
            "Work only on a cold engine.",
            "The cylinder head is aluminum. A cross-threaded or over-tightened plug damages it.",
            "Put every ground strap back. BMW shows them at cylinder 1 and between cylinders 2 and 3.",
            "If the car was built from September 2002 to November 2004 and has shiny all-black Bremi coils, ask a dealer about emissions recall 05E-A01 before you buy coils.",
        ),
        source = "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/10-ENGINE-Replacing_Your_Spark_Plugs_and_Coils/" +
            "10-ENGINE-Replacing_Your_Spark_Plugs_and_Coils.htm",
    ),
    RepairGuide(
        id = "e46-camshaft-sensor",
        title = "Camshaft position sensors",
        cars = E46_SIXES,
        signs = "On E46 sixes, a failing camshaft sensor sets a camshaft code, and the engine may lose power, run rough, or stall. " +
            "Oil inside the sensor's plug is a sign that it is failing.",
        difficulty = Difficulty.Moderate,
        time = "About 3 hours for the intake sensor, less for the exhaust sensor",
        tools = listOf(
            "5 millimeter hex bit",
            "19 millimeter wrench",
            "32 millimeter wrench for the VANOS solenoid",
            "Flathead screwdriver",
            "Torque wrench",
        ),
        parts = listOf(
            "A genuine BMW intake or exhaust camshaft sensor with a new O-ring",
            "New sensor bolt, or blue threadlocker for the old one",
            "Two sealing washers, if the VANOS oil line has to come off",
        ),
        steps = listOf(
            "Use the code to pick the sensor. P0340 to P0344 mean the intake sensor. P0365 to P0369 and BMW's own P1397 mean the exhaust sensor. Work on a cold engine with the battery disconnected.",
            "For the exhaust sensor, go to the right front of the cylinder head. Unplug the sensor, remove its 5 millimeter hex bolt, and pull it out. Then go to the last two steps.",
            "For the intake sensor, remove the engine covers, unplug the airflow sensor, and lift out the air filter box.",
            "Pull off the crankcase vent hose at the front of the valve cover.",
            "Unplug the VANOS solenoid, and unscrew it with the 32 millimeter wrench. If the oil line is in the way, remove its 19 millimeter bolt. Catch the oil that drips.",
            "Remove the sensor's 5 millimeter hex bolt. Find its plug below the throttle and behind the alternator, and disconnect it.",
            "Pull the sensor out, and note how its wire runs. Run the new wire the same way.",
            "Oil the new O-ring, push the sensor in until it sits flush, and tighten its small bolt snug, not hard.",
            "Refit everything you removed, with a new seal ring on the VANOS solenoid at 30 newton meters, and two new washers on the " +
                "oil line at 32. Clear the code, and drive the car to see if it comes back.",
        ),
        cautions = listOf(
            "Buy an original equipment sensor. Owners warn that these engines are fussy about aftermarket ones.",
            "Do not force the sensor in with the bolt. Push it flush by hand first.",
        ),
        source = "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/19-FUEL-Camshaft_Sensor_Replacement/19-FUEL-Camshaft_Sensor_Replacement.htm",
    ),
)
