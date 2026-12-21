package app.otto.garage.guide

import app.otto.garage.playbook.E46_M54
import app.otto.garage.playbook.E46_SIXES

internal val BMW_E46_SERVICE_GUIDES = listOf(
    RepairGuide(
        id = "e46-cooling-overhaul",
        title = "Cooling system overhaul",
        cars = E46_M54,
        signs = "On the E46, the plastic and rubber cooling parts fail with age, so the coolant level drops, you smell coolant, or " +
            "the temperature climbs. Owners replace the pump, thermostat, hoses, and expansion tank together every 60,000 to " +
            "80,000 miles.",
        difficulty = Difficulty.Moderate,
        time = "Plan most of a day",
        tools = listOf(
            "32 millimeter fan wrench and a pulley holder",
            "Socket set and a torque wrench",
            "Hose clamp tools",
            "Drain pan",
            "Cooling system pressure tester",
        ),
        parts = listOf(
            "Water pump with a new O-ring, BMW 11517527910",
            "Thermostat, BMW 11537509227, and its gasket",
            "Expansion tank, BMW 17117573781, and a new cap",
            "Upper hose, BMW 17127510952, and lower hose, BMW 11531436408",
            "8.4 liters of BMW coolant mixed with distilled water",
        ),
        steps = listOf(
            "With the engine fully cold, open the expansion tank cap, then drain the radiator and the engine block into a pan.",
            "Remove the fan and its clutch with the 32 millimeter wrench. The nut has a left-hand thread, so turn it clockwise to loosen it.",
            "Remove the drive belt and the fan shroud.",
            "Remove the four water pump bolts and pull the pump out. Fit the new pump with a new O-ring, and tighten the bolts to 10 newton meters.",
            "Replace the thermostat and its gasket.",
            "Replace the upper and lower radiator hoses, and then the expansion tank.",
            "Refit the shroud, belt, fan, and clutch.",
            "Fill the expansion tank to the maximum mark, and open the bleed screw on the expansion tank.",
            "Start the engine with the heater on full hot. Keep adding coolant, and close the bleed screw when a steady stream comes out with no bubbles.",
            "Let the engine reach full temperature so the thermostat opens. Watch the temperature gauge and look for leaks.",
            "When the engine is completely cold again, check the level and top it up.",
        ),
        cautions = listOf(
            "Never open the cap or the bleed screw on a hot engine.",
            "If the temperature climbs past normal, switch the engine off. Air may be trapped in the system.",
            "Coolant is poisonous to pets and children. Catch all of it.",
            "Check the part numbers against your VIN.",
        ),
        source = "https://catatwo.github.io/e46vault/maintenance/diy/cooling-system-overhaul/",
    ),
    RepairGuide(
        id = "e46-spark-plugs",
        title = "Spark plugs and ignition coils",
        cars = E46_M54,
        signs = "On the M54 engine, worn spark plugs and old coils cause a rough idle, a stumble under load, and misfire codes. " +
            "Plugs are due every 100,000 miles.",
        difficulty = Difficulty.Easy,
        time = "About 1 hour",
        tools = listOf(
            "Thin-wall 16 millimeter spark plug socket",
            "10 millimeter socket",
            "Ratchet and extension",
            "Torque wrench",
            "Compressed air",
        ),
        parts = listOf(
            "Six spark plugs, NGK BKR6EQUP or Bosch FGR7DQP+",
            "New coils for any that are cracked or burned",
        ),
        steps = listOf(
            "Let the engine cool, and pull the engine cover off.",
            "Unplug all six ignition coils.",
            "Remove the 10 millimeter bolts, if your coils have them, and pull the coils straight out. Later coils have no bolts.",
            "Look at each coil and its boot for cracks, burn marks, or oil. Oil means the valve cover gasket leaks.",
            "Blow the dirt out of the spark plug wells before you loosen a plug.",
            "Remove the old plugs with the 16 millimeter socket, and keep them in order, so you can match a bad one to its cylinder.",
            "Start each new plug by hand. Then tighten it to 25 newton meters.",
            "Refit the coils, their plugs, any ground straps, and the engine cover. Then start the engine and check that it idles smoothly.",
        ),
        cautions = listOf(
            "Do not adjust the gap on these plugs. They come set from the factory.",
            "The cylinder head is aluminum. A cross-threaded or over-tightened plug damages it.",
            "Wear eye protection when you use compressed air.",
        ),
        source = "https://catatwo.github.io/e46vault/maintenance/diy/spark-plugs/",
    ),
    RepairGuide(
        id = "e46-camshaft-sensor",
        title = "Camshaft position sensors",
        cars = E46_SIXES,
        signs = "On E46 sixes, a failing camshaft sensor sets a camshaft code, and the engine may stall or start slowly. Oil inside " +
            "the sensor's plug is a sign that it is failing.",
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
        ),
        steps = listOf(
            "Use the code to pick the sensor. P0340 to P0344 mean the intake sensor, and P0365 to P0369 mean the exhaust sensor. Work on a cold engine with the battery disconnected.",
            "For the exhaust sensor, go to the right front of the cylinder head. Unplug the sensor, remove its 5 millimeter hex bolt, and pull it out. Then go to the last two steps.",
            "For the intake sensor, remove the engine covers, unplug the airflow sensor, and lift out the air filter box.",
            "Pull off the crankcase vent hose at the front of the valve cover.",
            "Unplug the VANOS solenoid, and unscrew it with the 32 millimeter wrench. If the oil line is in the way, remove its 19 millimeter bolt. Catch the oil that drips.",
            "Remove the sensor's 5 millimeter hex bolt. Find its plug below the throttle and behind the alternator, and disconnect it.",
            "Pull the sensor out, and note how its wire runs. Run the new wire the same way.",
            "Oil the new O-ring, push the sensor in until it sits flush, and tighten the bolt to the factory torque.",
            "Refit everything you removed, clear the code, and drive the car to see if it comes back.",
        ),
        cautions = listOf(
            "Buy a genuine sensor. Owners report that cheap ones bring the code back or make the car stall.",
            "Do not force the sensor in with the bolt. Push it flush by hand first.",
        ),
        source = "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/19-FUEL-Camshaft_Sensor_Replacement/19-FUEL-Camshaft_Sensor_Replacement.htm",
    ),
)
