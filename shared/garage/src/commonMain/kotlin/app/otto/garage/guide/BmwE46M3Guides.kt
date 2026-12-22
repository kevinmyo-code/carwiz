package app.otto.garage.guide

import app.otto.garage.playbook.E46_M3

internal val BMW_E46_M3_GUIDES = listOf(
    RepairGuide(
        id = "s54-rod-bearing-check",
        title = "Rod bearing history check",
        cars = E46_M3,
        signs = "On the E46 M3, the connecting rod bearings can wear out or fail and take the engine with them. The signs are a knock " +
            "or rattle from the engine, but they may come too late. Do this check on any E46 M3 you own or want to buy.",
        difficulty = Difficulty.Easy,
        time = "About 30 minutes, and one call to a dealer",
        tools = listOf("Flashlight", "Phone camera", "An oil sample kit from a test lab"),
        parts = listOf("None to check. At an oil change, use the oil on the label of your engine, SAE 10W-60"),
        steps = listOf(
            "Find the month the car was built, on the label by the driver's door. BMW's bearing campaign covers cars built from " +
                "February 12, 2001 to May 22, 2003.",
            "Look at the pillar between the front and rear side windows, where the door latches. A small BMW label with the number " +
                "422 punched out means that BMW replaced the bearings.",
            "A label with 356 is not enough. BMW did that earlier campaign on cars built from October 2001 to February 2002, then " +
                "called those cars back for 422.",
            "Call a BMW dealer with the VIN. Ask whether service action 422 is done or still open, and ask for the service history.",
            "Look through the car's own papers for a bearing job. BimmerWorld's president says that every S54 needs one at some " +
                "point, whatever the build date.",
            "Check the oil label on the radiator fan shroud. It must say 10W-60. Cars built up to June 18, 2001 left the factory with " +
                "5W-30, and BMW changed them over.",
            "At the next oil change, send a sample to an oil lab. Lead points to the bearings. One test proves little, so repeat it " +
                "at each oil change, and watch for a sudden rise.",
            "With no record of the job and more than 70,000 miles, plan to have a shop inspect or replace the bearings.",
        ),
        cautions = listOf(
            "If the engine knocks or rattles, switch it off and have the car towed. Do not rev it to find the noise.",
            "Warm the engine up gently. Stay below about 3,000 to 4,000 rpm until the oil is near 170 degrees Fahrenheit.",
            "BMW's extended engine warranty of 6 years or 100,000 miles is over, so a dealer may charge for the work.",
            "The bearing job needs the oil pan off and exact bolt stretch. Leave it to a shop that knows the S54.",
        ),
        source = "https://grassrootsmotorsports.com/project-cars/2004-bmw-m3/bmw-rod-bearings-what-the-real-story-here",
    ),
    RepairGuide(
        id = "s54-valve-clearance",
        title = "Valve clearance check and adjustment",
        cars = E46_M3,
        signs = "The E46 M3 has solid valve adjusters, so its valve clearance needs a check about every 30,000 miles. Loud ticking from " +
            "the top of the engine, or no record of the job, means it is due.",
        difficulty = Difficulty.Hard,
        time = "Plan a full day, then 24 hours for the sealant to cure",
        tools = listOf(
            "Long angled feeler gauges in metric sizes",
            "Magnetic valve shim tool",
            "Micrometer",
            "32 millimeter socket, or BMW's crank socket if the crank bolt has four Torx screws",
            "Fan clutch wrench and holder",
            "5/8 inch spark plug socket",
            "Torque wrench",
            "Small mirror and clean lint-free rags",
        ),
        parts = listOf(
            "Set of S54 valve shims",
            "All the gaskets and washers of the valve cover job",
            "Six spark plugs, if yours are due",
        ),
        steps = listOf(
            "Let the engine stand overnight. BMW measures with the engine no warmer than 35 degrees Celsius, or 95 Fahrenheit.",
            "Disconnect the battery. Remove the air filter box, then the fan and its shroud. The fan nut has a left-hand thread.",
            "Remove the valve cover. The guide for the M3 valve cover gasket has every step. Then take out the six spark plugs, and cover " +
                "their holes.",
            "Turn the engine clockwise by the crank bolt until the cam lobes of the first valves you want point straight up.",
            "Slide the feeler gauge between the cam and the rocker arm. The intake valves need 0.18 to 0.23 millimeters. The exhaust " +
                "valves need 0.28 to 0.33. Write every number down.",
            "Turn the crank and measure until you have all 24 valves. Leave each one that is in range alone.",
            "Before you change a shim, cover the oil return and vent holes and the opening over the timing chain with clean rags. Take " +
                "the rags out each time before you turn the engine, or the chain can pull them in.",
            "For a valve out of range, lift the retaining clip off the rocker shaft, slide the rocker arm aside by hand, and pick " +
                "the shim out with the magnet.",
            "Measure the old shim. The new one is the old thickness, plus the clearance you measured, minus the clearance you want.",
            "Set the new shim in, and slide the rocker arm back without pushing the shim out. Check with a mirror that the shim sits flat.",
            "Press the clip on until it snaps over the shaft on both sides. Take the rags out, turn the engine two full " +
                "turns, and measure that valve again.",
            "When all 24 are right, take every rag out and count them. Refit the spark plugs, the valve cover, the fan, and the filter box.",
        ),
        cautions = listOf(
            "A shim that falls into the engine can wreck it. Keep a clean cloth under the valve you work on.",
            "Turn the engine only clockwise and only by hand.",
            "Do not scratch the face where the valve cover seals.",
            "A wrong shim can burn a valve or wreck the engine. If your numbers do not add up, stop and go to a shop that knows the S54.",
        ),
        source = "https://assets.ecstuning.com/edoc/PDF_23713_BMW_S54_ECS_Valve_Adjustment_Guide.pdf",
    ),
    RepairGuide(
        id = "s54-spark-plugs",
        title = "Spark plugs",
        cars = E46_M3,
        signs = "On the E46 M3, worn spark plugs cost power and mileage and make the engine run less smoothly. BMW allows up to 100,000 " +
            "miles, but BimmerWorld suggests new ones every 50,000 to 60,000.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf(
            "T30 Torx bit",
            "13 millimeter socket",
            "5/8 inch spark plug socket and an extension",
            "Torque wrench",
        ),
        parts = listOf("Six NGK DCPR8EKP spark plugs"),
        steps = listOf(
            "Let the engine cool completely, and switch the ignition off.",
            "Remove the cabin filter and its housing, which is held by four T30 screws. If the strut brace is in the way, remove its " +
                "four 13 millimeter nuts.",
            "Pull off the vent hose, remove the oil cap and the screws of the plastic engine cover, and lift the cover off. Put the oil cap back on.",
            "Unlock the plug on each ignition coil and pull it off. Then pull the coils straight up.",
            "Look down each well. Oil there means that the spark plug tube seals leak. Clean out oil and dirt before you loosen a plug.",
            "Unscrew the plugs, and keep them in order, so you can match a bad one to its cylinder.",
            "Do not bend the electrodes. The gap of this plug is fixed.",
            "Start each new plug by hand, dry, with no anti-seize. Tighten it to 23 newton meters, which is about 17 foot-pounds.",
            "Push each coil down so that the lug on the engine sits in the notch under its rubber seal. Then push its plug on and lock it.",
            "Refit the cover, the vent hose, the strut brace, and the cabin filter housing. Start the engine and check that it idles smoothly.",
        ),
        cautions = listOf(
            "Work only on a cold engine with the ignition off. The voltage at a coil can kill.",
            "The cylinder head is aluminum. A cross-threaded or over-tightened plug damages it.",
            "On a car built up to July 2003, look at the coils while they are out. Shiny all-black Bremi coils from some weeks fail, " +
                "and BMW then says to replace all six.",
        ),
        source = "https://workshop-manuals.com/bmw/3_series_e46/m3_s54_coupe/2_repair_instructions/12__engine_electrical_system_(s54)/" +
            "12__ignition_wires_spark_plugs/1_ra__replacing_all_spark_plugs_(s54)/",
    ),
)
