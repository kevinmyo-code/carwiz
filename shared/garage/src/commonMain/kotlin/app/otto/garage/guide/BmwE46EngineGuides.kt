package app.otto.garage.guide

import app.otto.garage.playbook.E46_M3
import app.otto.garage.playbook.E46_M54
import app.otto.garage.playbook.E46_SIXES

internal val BMW_E46_ENGINE_GUIDES = listOf(
    RepairGuide(
        id = "e46-crankcase-vent",
        title = "Crankcase vent valve (CCV) and hoses",
        cars = E46_SIXES,
        signs = "On E46 sixes, the crankcase vent hoses go brittle from oil and heat and split, so you hear a hiss under the intake " +
            "manifold, the idle gets rough, and lean or misfire codes set.",
        difficulty = Difficulty.Hard,
        time = "About 4 hours",
        tools = listOf(
            "Socket set with hex and Torx bits",
            "Screwdrivers",
            "Needle-nose pliers",
            "A stiff wire to clear the drain hole",
        ),
        parts = listOf(
            "Crankcase vent valve",
            "The vent hoses and pipes, and the drain hose to the dipstick tube",
            "A sealing ring for the dipstick tube and one for the throttle body",
            "If your winters go below freezing, BMW's insulated valve and hoses and a new dipstick tube",
        ),
        steps = listOf(
            "With the engine cold, disconnect the negative battery cable and take off the engine cover.",
            "Unplug the airflow sensor, loosen the clamp on its duct, and lift out the air filter box. Then remove the throttle body.",
            "Pull the purge valve off its bracket and move it aside.",
            "Take the vent pipe off the front corner of the valve cover. Squeeze its collar, or break the collar if you are fitting a new pipe.",
            "At the middle of the intake manifold, squeeze the release tab and pull the vent pipe off.",
            "Unclip the fuel lines and the oil sensor wire from the dipstick tube. Take the drain hose off the bottom, remove the bolt that holds the tube, and pull the tube out.",
            "Check that the drain hole in the dipstick tube is clear. A stiff wire helps.",
            "Pull the hoses off the vent valve, remove its fasteners, and take the valve out.",
            "Bolt in the new valve, and connect the new hoses. Push each one on until it clicks.",
            "Refit the dipstick tube with a new sealing ring and its new drain hose, and tighten its bolt to 22 newton meters. Then connect the hoses to the manifold and the valve cover.",
            "Refit the throttle body with a new sealing ring, then the purge valve and the air filter box. Check every hose and plug against your photos before you start the engine.",
        ),
        cautions = listOf(
            "Work on a cold engine.",
            "Expect the old hoses to break as you pull them. Have the full hose set on hand before you start.",
            "Take photos of the hose routing first. A purge hose put back in the wrong place can set a fuel vapor code.",
            "Water can freeze in the old valve, hoses, and dipstick tube. BMW found that this can crack the valve cover and even wreck an M54 engine, so do this job before winter.",
            "On a 323 or 328 built from November 1998 to early February 2000, ask a dealer about emissions recall 02E-A01 first. It replaces the vent hose for free.",
        ),
        source = "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/12-ENGINE-Crankcase_Breather_Valve_Replacement/12-ENGINE-Crankcase_Breather_Valve_Replacement.htm",
    ),
    RepairGuide(
        id = "e46-disa-valve",
        title = "DISA intake valve",
        cars = E46_M54,
        signs = "On the M54 engine, the DISA valve on the intake manifold wears, so you hear a loud rattle from the engine bay, the " +
            "car hesitates at low rpm, the idle is rough, or lean codes set.",
        difficulty = Difficulty.Easy,
        time = "1 to 2 hours",
        tools = listOf(
            "T30 and T40 Torx bits and a ratchet",
            "Flat and Phillips screwdrivers",
            "Hose clamp pliers",
            "Torque wrench",
            "Work light",
        ),
        parts = listOf(
            "DISA valve with its seal. The 2.5 liter engine takes BMW 11617544806, and the 3.0 takes 11617544805. A SULEV 325 with the M56 engine takes the 3.0 one",
        ),
        steps = listOf(
            "With the engine off and cool, release the four latches on the air filter box lid. Only the front one on the driver's side is easy to see.",
            "Unplug the airflow sensor, loosen the clamp, and pull the intake boot off the sensor.",
            "Pull the air tube out of the lid and out of the intake at the cowl, then lift the lid out of the car.",
            "Pull the breather hose off the intake boot and move it aside.",
            "Press the clip on the DISA valve's plug, pull the plug off, and remove the two Torx bolts.",
            "Slide the valve out about one inch, and turn the flap down with a finger until it is closed.",
            "Turn the valve slightly to clear the parts around it, and slide it out.",
            "Wipe the sealing face inside the manifold clean with a lint-free towel.",
            "Hold the new valve's flap closed, slide the valve in, and press until it is fully seated.",
            "Tighten the two bolts to 10 newton meters, which is 7 foot-pounds.",
            "Push the plug on until it clicks, then refit the breather hose, the air tube, the lid, the boot, and the airflow sensor plug.",
        ),
        cautions = listOf(
            "If the valve rattles, replace it right away. The pin that holds the flap can come out and get sucked into the engine.",
            "If the pin or a piece of the flap is missing from the old valve, find it before you start the engine.",
        ),
        source = "https://blog.ecstuning.com/bmw-m54-disa-valve-installation-instructions/",
    ),
    RepairGuide(
        id = "e46-valve-cover-gasket",
        title = "Valve cover gasket",
        cars = E46_M54,
        signs = "On the M54 engine, the valve cover gasket hardens and leaks, so you smell burning oil, see oil down the side of " +
            "the engine, or find oil in the spark plug wells with a misfire.",
        difficulty = Difficulty.Moderate,
        time = "About 2 hours",
        tools = listOf(
            "8 and 10 millimeter sockets",
            "Ratchet and extensions",
            "Small flathead screwdriver",
            "Plastic scraper",
            "Torque wrench",
        ),
        parts = listOf(
            "Valve cover gasket set, with the spark plug well gaskets",
            "15 new sealing grommets for the cover bolts",
            "Oil-resistant RTV sealant",
        ),
        steps = listOf(
            "With the engine cold, disconnect the battery and take off the engine cover.",
            "Lift the lock on each ignition coil plug, and pull all six plugs off.",
            "Remove the two 10 millimeter bolts on each coil, and pull the coils straight up. Later coils have no bolts and just pull out.",
            "Press the lock on the breather hose and pull it off the cover. Then remove the 8 millimeter nut and the ground strap " +
                "at the center of the cover. Some cars have a second strap.",
            "Unclip the coil wiring and lay it on the left side of the engine. Move the oxygen sensor plugs and the secondary air vacuum hose out of their holders.",
            "Remove the fifteen 10 millimeter cover bolts, and lift the cover off. If it sticks, look for a missed bolt.",
            "Check the cover for cracks near the bolt holes and near the VANOS unit. Replace a cracked cover.",
            "Clean the groove and the sealing faces, and fit the new gasket, well gaskets, and grommets.",
            "Put a small bead of sealant where the VANOS unit meets the cylinder head, and at the half-moon corners at the front " +
                "and rear.",
            "Lower the cover and start every bolt by hand. Tighten them in small steps, crosswise from the inside out, to 10 newton " +
                "meters.",
            "Refit the wiring, the ground strap, the coils, and the engine cover. Give the sealant at least an hour to set, then run the engine and look for leaks.",
        ),
        cautions = listOf(
            "Keep old gasket pieces and washers out of the engine and the spark plug wells.",
            "Do not clean the parts with chlorinated brake cleaner.",
            "Replace any coil boot that is soaked in oil.",
            "The SULEV version of the 325 has the M56 engine, which takes a different gasket set. Check which engine you have before you order.",
            "The M54 set changed in September 2002. Cars built before then take BMW 11129070990, and later ones take 11120030496.",
        ),
        source = "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/16-ENGINE-Tackling_Your_Valve_Cover/16-ENGINE-Tackling_Your_Valve_Cover.htm",
    ),
    RepairGuide(
        id = "e46-oil-filter-housing-gasket",
        title = "Oil filter housing gasket",
        cars = E46_SIXES,
        signs = "On E46 sixes, the gasket behind the oil filter housing leaks, so you see oil at the front left of the engine, " +
            "around the alternator and the power steering pump.",
        difficulty = Difficulty.Moderate,
        time = "3 to 5 hours",
        tools = listOf(
            "36 millimeter socket and a 6 inch extension",
            "32 millimeter fan wrench and a pulley holder, if the car has a belt-driven fan",
            "19 millimeter wrench",
            "13 millimeter sockets",
            "Small flathead screwdriver",
            "Drain pan",
            "Torque wrench",
        ),
        parts = listOf(
            "Oil filter housing gasket",
            "New sealing washers for the VANOS oil line",
            "Oil filter and engine oil",
        ),
        steps = listOf(
            "With the engine cold, disconnect the battery and remove the air filter box. If the car has a belt-driven fan, take it off. " +
                "Its nut has a left-hand thread, so turn it clockwise to loosen it. Then remove the drive belt and the alternator. " +
                "Put a drain pan under the left side of the engine.",
            "Unbolt the power steering reservoir, and move it toward the left headlight with its hoses attached.",
            "Pull the purge valve off its bracket, and unplug the oil sensors on the housing.",
            "Loosen the oil filter lid with the 36 millimeter socket until you see its O-ring, and let the oil drain down.",
            "Remove the VANOS oil line below the housing with the 19 millimeter wrench. Cover the line and the hole to keep dirt out.",
            "Remove the three 13 millimeter power steering pump bolts, and push the pump away from the housing. Mark where each bolt goes, because the lengths differ.",
            "Remove the six 13 millimeter housing bolts, mark where each goes, and pull the housing off.",
            "Pick the old gasket out, clean both sealing faces, and check that the alignment dowels are in place.",
            "Fit the new gasket dry or with a little clean engine oil, set the housing on the dowels, and put every bolt back in its own hole.",
            "Tighten the bolts evenly to 22 newton meters.",
            "Refit the pump, the oil line with new sealing washers at 32 newton meters, the reservoir, the sensors, the alternator, " +
                "the belt, and the fan.",
            "Fit a new oil filter and tighten its lid to 25 newton meters. Top up the oil, run the engine, and look for leaks.",
        ),
        cautions = listOf(
            "Do not use sealant or grease on the gasket. Grease can let it slip.",
            "The housing bolts thread into soft metal, and several owners stripped them. BMW gives 22 newton meters, so do not go past it.",
            "One owner found a power steering pump bolt that he could reach only from below. If you go under the car, use ramps or " +
                "jack stands, never a jack alone.",
        ),
        source = "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/11-ENGINE-Oil_Filter_Housing_Gasket_Replacement/11-ENGINE-Oil_Filter_Housing_Gasket_Replacement.htm",
    ),
    RepairGuide(
        id = "e46-vanos-seals",
        title = "VANOS seals",
        cars = E46_SIXES,
        signs = "On E46 sixes, the seals inside the VANOS unit harden, so the engine feels weak below 3,000 rpm, hesitates, idles " +
            "unevenly, or sets a camshaft position code.",
        difficulty = Difficulty.Hard,
        time = "6 hours or more",
        tools = listOf(
            "T30 and T25 Torx sockets",
            "8 millimeter hex bit",
            "8, 10, 11, and 13 millimeter sockets, and a 19 millimeter wrench",
            "32 millimeter wrench and a pulley holder, if the car has a mechanical fan",
            "Torque wrench for 8 to 50 newton meters",
            "Razor knife and a pick",
        ),
        parts = listOf(
            "VANOS seal repair kit",
            "VANOS gasket, BMW 11361433817",
            "Two oil line washers, BMW 32411093596",
            "Two sealing rings for the large front plugs",
            "Valve cover gasket set, if the old one has many miles",
            "RTV sealant",
        ),
        steps = listOf(
            "With the engine cold, switch the ignition off and disconnect the battery. Remove the shroud, the cabin filter housing, the coils, the valve cover, and the fan if it is belt-driven. The fan nut has a left-hand thread, so turn it clockwise to loosen it.",
            "Unplug the VANOS solenoids, the exhaust camshaft sensor, and the thermostat. Remove the oil line with a 19 millimeter wrench, then the engine lift bracket.",
            "Cover the belts, and remove the two large plugs on the front of the unit with the 8 millimeter hex bit. Oil will run out.",
            "Pull the two small caps with pliers. Then remove the T30 bolt behind each one. These bolts have left-hand threads, so turn them clockwise to loosen them.",
            "Remove the six nuts and the top right bolt, and pull the unit straight off the engine. Do not turn the engine while the unit is off.",
            "On a bench, mark which piston is intake and which is exhaust, and remove the cylinder covers. Hold the exhaust cover down while you take its bolts out, because a strong spring pushes it off.",
            "Cut the four old rings off each piston without nicking the metal. Fit the new O-rings first, then the new black seals over them.",
            "Oil the seals and the cylinders, and work each piston into its cylinder to press the seals to size. Leave each one in for two minutes.",
            "Put the unit back together. Press the exhaust cover down against the spring while you start its bolts, and tighten the cover bolts evenly to 10 newton meters. Fit new O-rings on the two small caps.",
            "Fit the new gasket and the unit, and tighten the nuts and the bolt evenly to 8 newton meters. Push the intake piston in " +
                "with a finger until it meets the splined shaft. Then tighten the two left-hand bolts to 10 newton meters, turning " +
                "them counterclockwise.",
            "Refit the caps, the front plugs with new sealing rings at 50 newton meters, the lift bracket, the oil line with two new washers at 32 newton meters, and the plugs.",
            "Put sealant where the unit meets the head and at the half-moon corners. Refit the valve cover at 10 newton meters, then " +
                "the coils and fan. Wait at least an hour, then check the oil.",
        ),
        cautions = listOf(
            "Many torque wrenches do not work on left-hand threads, and the bolts will break. Check yours first.",
            "Keep the T30 bit square to the bolt when you first loosen it, or the head strips.",
            "BMW does this job with tools that lock the camshafts and crankshaft, and warns that turning the engine with the unit " +
                "off can let the valves hit the pistons. If anything moved, have the timing checked before you start it.",
            "The seals need about 200 miles of driving to bed in.",
            "If you have not worked inside an engine before, give this job to a shop.",
        ),
        source = "https://beisansystems.com/?p=120",
    ),
    RepairGuide(
        id = "s54-valve-cover-gasket",
        title = "Valve cover gasket and spark plug tube seals",
        cars = E46_M3,
        signs = "On the E46 M3, the valve cover gasket and the spark plug tube seals leak, so you smell burning oil when the engine " +
            "is hot, or find oil in the spark plug wells.",
        difficulty = Difficulty.Moderate,
        time = "2 to 3 hours, then 24 hours for the sealant to cure",
        tools = listOf(
            "Metric sockets, including 13 millimeter",
            "T30 Torx bit",
            "Torque wrench that reads inch-pounds",
            "Pick tools and small screwdrivers",
            "Lint-free rags and brake cleaner",
        ),
        parts = listOf(
            "Valve cover gasket, BMW 11127832034",
            "Six spark plug tube seals, BMW 11127831271",
            "13 seal washers, BMW 11127830972",
            "Two seal washers, BMW 11121437395",
            "Two crush washers for the oil line, BMW 07119963129",
            "High-temperature silicone gasket maker",
        ),
        steps = listOf(
            "With the engine cold, disconnect the battery and remove the cabin filter and its housing, which is held by four T30 screws.",
            "Remove the four 13 millimeter nuts and the strut brace. Then remove the vent hose and the plastic engine cover, and put the oil cap back on.",
            "Unplug the exhaust camshaft sensor and all six coils, and unbolt the coil ground strap from the cylinder head. Take " +
                "photos as you unclip the wiring and the oxygen sensor plugs, then lay them aside.",
            "Pull the six coils straight up.",
            "Remove the hollow bolt on the oil line. Hold its two washers with a pick, so they do not fall into the engine.",
            "Remove the 15 cap nuts and their washers, and lift the cover straight up.",
            "Remove the old gasket and the six tube seals, and wipe both faces clean.",
            "Put gasket maker only where the VANOS unit meets the cylinder head, on both sides, and at the half-moon corners at the " +
                "rear of the head.",
            "Set the new gasket and the six tube seals in place. Lower the cover without sliding it, so the guide pins go into their " +
                "holes, and tighten the 15 cap nuts by hand with new washers. BMW puts the lower kind of washer at the front, so " +
                "match each new one to the one that came off.",
            "Tighten the cap nuts diagonally, from the inside out, to 20 inch-pounds. Wait about an hour. Then go to 55, and then " +
                "to 89 inch-pounds, which is 10 newton meters.",
            "Refit the oil line bolt with new washers, and tighten it to 25 newton meters, which is about 18 foot-pounds.",
            "Refit the coils, the ground strap, wiring, covers, and strut brace. Let the sealant cure for 24 hours before you start " +
                "the engine.",
        ),
        cautions = listOf(
            "The torque for the cover is in inch-pounds, not foot-pounds.",
            "The plastic plugs are brittle. Press the clips, and do not pull on the wires.",
            "Do not drop washers or old gasket pieces into the engine.",
        ),
        source = "https://www.fcpeuro.com/blog/how-to-replace-s54-valve-cover-gaskets",
    ),
)
