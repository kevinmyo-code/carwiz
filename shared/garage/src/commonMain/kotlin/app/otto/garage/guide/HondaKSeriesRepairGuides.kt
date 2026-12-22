package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch
import app.otto.garage.playbook.acuraCar
import app.otto.garage.playbook.civicCar
import app.otto.garage.playbook.civicTypeR
import app.otto.garage.playbook.hondaCar

internal val VALVE_COVER_OVERSPRAY_CARS = listOf(
    civicCar(2006..2010, 2.0),
    hondaCar("Accord", 2006..2010, liters = 2.4),
    hondaCar("CR-V", 2007..2010, liters = 2.4),
    hondaCar("Element", 2006..2010, liters = 2.4),
)

internal const val SEAL_THE_FOUR_CORNERS =
    "Put a small dab of liquid gasket on the four spots where the head's surface has a joint: two at the timing chain case, and two at the last " +
        "cam holder at the other end. Fit the cover within 4 minutes."

internal const val COVER_NUT_ORDER =
    "Tighten the cover nuts in three passes. Start with the one beside the oil filler cap, go on to the timing chain end, and do the far end last."

internal const val WAIT_BEFORE_STARTING = "Wait 30 minutes before you add oil and 3 hours before you start the engine, so the liquid gasket can set."

internal val HONDA_K_SERIES_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "honda-k20-spark-plugs",
        title = "Spark plugs on the K20 Civic Si and Type R",
        cars = K20_CIVICS,
        signs = "Worn plugs cause a rough idle, a misfire under load, or worse fuel economy. Oil on a plug's threads or in its hole points to the " +
            "valve cover's tube seals. A wet or sooty tip points to oil burning or a rich mixture.",
        difficulty = Difficulty.Easy,
        time = "About 1 hour",
        tools = listOf(
            "Metric sockets, a long extension, and a ratchet",
            "Spark plug socket with a rubber insert or magnet",
            "Torque wrench",
            "Wire type spark plug gap gauge",
            "Compressed air or a shop vacuum",
        ),
        parts = listOf(
            "Four iridium plugs. For the 2006 to 2011 Civic Si, Honda lists NGK IFR7G-11KS or IZFR7G-11KS by year, or Denso SK22PR-M11S.",
            "For a Type R, match the number in its own manual. Honda lists heat range 7 iridium plugs for the Japanese sedan.",
            "Anti-seize compound",
        ),
        steps = listOf(
            "Let the engine cool fully.",
            "Take off the ignition coil cover on top of the engine. It has four fasteners.",
            "Blow or vacuum the dirt away from around the coils.",
            "Unplug the four coils, take out their bolts, and pull each coil straight up. Keep them in order.",
            "Loosen each plug with the plug socket, and lift it out. Lay the plugs in cylinder order and compare their tips.",
            "Check each new plug's gap with a wire gauge. It should be 1.0 to 1.1 millimeters. Do not bend an iridium plug to fit. Swap it for another.",
            "Wipe a small amount of anti-seize on the threads, as Honda's manual says, and keep it off the tip.",
            "Thread each plug in by hand until it seats. If it binds, back it out and start again.",
            "Tighten the plugs with a torque wrench. Honda's manuals for the 2006 to 2009 Civic Si say 18 newton meters, or 13 foot pounds. The 2010 and 2011 manuals say 25, or 18 foot pounds.",
            "Push the coils down, plug them in, and tighten their bolts to 12 newton meters. Refit the cover.",
            "Start the engine, and check that it idles smoothly with no warning light.",
        ),
        cautions = listOf(
            "Never remove plugs from a hot engine. The threads in the aluminum head can tear out.",
            "Do not clean an iridium tip with a wire brush.",
            "No manual page for the Japanese or European Type R was found, so use the torque from its own manual. The figures here are for the American Civic Si.",
        ),
        source = "https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Spark%20Plug/Service%20and%20Repair/",
    ),
    RepairGuide(
        id = "honda-k20-valve-adjustment",
        title = "Valve clearance adjustment on the K20",
        cars = K20_CIVICS + acuraCar("RSX", 2002..2006),
        signs = "Steady ticking from the top of the engine means a valve gap is too wide. A gap that is too tight is quiet, but it can cause a rough " +
            "idle, a hard start, or a burned exhaust valve. Check the gaps at high mileage, or on a car that is driven hard.",
        difficulty = Difficulty.Moderate,
        time = "2 to 4 hours, plus a 3 hour wait before the first start",
        tools = listOf(
            "Feeler gauges from 0.21 to 0.32 millimeters",
            "Honda valve adjuster 07MAA-PR70110 and locknut wrench 07MAA-PR70120, or a similar tappet tool",
            "Torque wrench",
            "Socket and long ratchet for the crankshaft pulley bolt",
            "Floor jack and jack stands, if you reach the crank pulley from below",
        ),
        parts = listOf(
            "Valve cover gasket and spark plug tube seals, if the old ones are hard or damaged",
            "Honda liquid gasket, such as 08717-0004 or 08718-0009",
        ),
        steps = listOf(
            "Let the car sit overnight. The engine must be below 38 degrees Celsius, or 100 Fahrenheit.",
            "Take off the coil cover, the coils, the hoses and brackets on the valve cover, and then the valve cover. Take the spark plugs out too, so the engine turns easily.",
            "Turn the crank clockwise until cylinder 1, at the timing chain end, is at top dead center. The punch marks on both cam gears point up, and the line marks on the two gears face each other.",
            "On cylinder 1, slide the feeler gauge between each adjusting screw and its valve stem. The two intake gaps should be 0.21 to 0.25 millimeters.",
            "The two exhaust gaps should be 0.25 to 0.29 millimeters on the Civic Si, the Type R, and the RSX Type S. On the base RSX, and on the ordinary 2.0 liter Civic that was sold outside America, set them to 0.28 to 0.32.",
            "If a gap is wrong, loosen the locknut and turn the screw until the gauge slides with a slight drag.",
            "Oil the locknut threads, hold the screw still, and tighten the nut to 20 newton meters. On the cars with the wider gap, the exhaust nuts get 14. Then measure again, because the gap can move.",
            "Turn the crank 180 degrees clockwise, and do cylinder 3.",
            "Turn it 180 degrees more for cylinder 4, and another 180 for cylinder 2.",
            "Clean the valve cover groove, the gasket, and both metal faces until they are dry, and seat the gasket in the groove.",
            SEAL_THE_FOUR_CORNERS,
            "$COVER_NUT_ORDER End at 12 newton meters on the Civic, or 9.8 on the RSX.",
            WAIT_BEFORE_STARTING,
            "Refit the plugs, the coils, the hoses, and the cover. Then start the engine, listen for ticking, and look for oil at the cover.",
        ),
        cautions = listOf(
            "Never get under the car on a jack alone. Use jack stands.",
            "Never measure on a warm engine. The gaps change with heat.",
            "Turn the engine by hand, and only clockwise. Keep the key out of the car.",
            "Do not drop anything into the timing chain opening. Cover it with a clean rag, and take the rag out before you close up.",
            "No Honda page for the Japanese Type R sedan was found. The Type R gaps here match the American Civic Si and RSX Type S, so check them against the car's own manual first. An engine with other camshafts needs the cam maker's gaps.",
        ),
        source = "https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Valve%20Clearance/Adjustments/",
    ),
    RepairGuide(
        id = "honda-valve-cover-oil-leak",
        title = "Oil leak at the valve cover",
        cars = VALVE_COVER_OVERSPRAY_CARS + civicTypeR(2006..2011),
        signs = "Oil seeps from under the valve cover and runs down the engine, often with a burnt oil smell. Honda traced a leak like this to paint in the " +
            "cover's gasket groove, so a new gasket alone may leak again.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours, plus a 3 hour wait before the first start",
        tools = listOf(
            "Metric sockets and a torque wrench",
            "120 grit sandpaper",
            "A flat plastic putty spreader, about 3 millimeters thick, cut to fit the groove",
            "Plastic scraper, clean rags, and brake cleaner",
        ),
        parts = listOf(
            "Valve cover gasket and spark plug tube seals, if the old ones are hard or damaged",
            "Honda liquid gasket, such as 08717-0004 or 08718-0009",
        ),
        steps = listOf(
            "With the engine cold, wipe the valve cover's edge clean and find where the oil is fresh. In Honda's bulletin, the leak is at the end away from the timing chain, by the curved cutout under the breather hose.",
            "Take off the engine cover, the coil cover, and the four coils.",
            "Pull the dipstick, and move the breather hose and any line or bracket that is bolted across the cover. These parts differ by model, so take a photo first.",
            "Undo the cover's nuts, and lift the cover off without prying on the metal faces.",
            "Pull the gasket out, and look in the groove for paint. Rough or raised paint there lets oil past the gasket.",
            "Wrap the sandpaper around the putty spreader, and sand the paint out of the groove. Work away from the open engine.",
            "Wash the cover so no grit is left. Clean the gasket, or replace it if it is hard, flat, or torn, and seat it in the groove.",
            "Wipe the old sealant and oil off the cylinder head's face, and dry it.",
            SEAL_THE_FOUR_CORNERS,
            "Set the tube seals on the plug tubes, lower the cover, and slide it slightly back and forth to seat it. Replace any damaged nut washer.",
            "$COVER_NUT_ORDER End at 12 newton meters.",
            "Refit the coils, hoses, brackets, dipstick, and covers. $WAIT_BEFORE_STARTING",
            "Start the engine, let it warm up, and check the edge of the cover for fresh oil.",
        ),
        cautions = listOf(
            OIL_ON_HOT_PARTS,
            "Keep sanding dust and old sealant out of the engine. Lay a clean cloth over the cams while the cover is off, and take it out before you close up.",
            "Too much torque cracks the cover or squeezes the gasket out.",
            "Honda's bulletin covers American cars. A Type R's cover comes off the same way, but its leak may have another cause.",
        ),
        source = "https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Oil%20Leaks%20At%20The%20Cylinder%20Head%20Cover/",
    ),
    RepairGuide(
        id = "honda-civic-side-engine-mount-check",
        title = "Knock or rattle over bumps from the engine mount",
        cars = listOf(civicCar(2006..2010)),
        signs = "A knock or rattle comes from the front right, the passenger side on an American car, when you drive over bumps at about 15 to 20 " +
            "miles per hour. Honda traced it to the fluid-filled engine mount on that side. No trouble code sets.",
        difficulty = Difficulty.Easy,
        time = "20 minutes for the check. A shop replaces the mount.",
        tools = listOf("Flashlight", "Clean rag"),
        parts = listOf("Passenger side engine mount, ordered by VIN, and new bolts for the upper torque rod"),
        steps = listOf(
            "Drive slowly over a bump that you know, with the windows down and the radio off. Listen for whether the noise is at the front right or at the rear.",
            "Park, turn the engine off, let it cool, and open the hood.",
            "Find the large rubber mount between the engine and the body on the car's right side.",
            "Look at the rubber with a flashlight for tears. Look for fluid on the mount or running down below it.",
            "A torn or leaking mount needs replacing, and Honda says no more testing is needed.",
            "If the mount is dry and whole on a 2006 or early 2007 Civic, it can still rattle inside. A Honda shop can test that with a spacer in the mount.",
            "If the noise is at the rear on a 2006 to early 2009 coupe or Civic Si, ask a shop to put the car on a lift and squeeze the dust cover of each rear shock, as Honda bulletin 09-005 says. If a bump stop inside has slid down, Honda replaces both rear shocks. The squeeze means nothing with the wheels on the ground.",
            "If the noise comes while you turn the wheel slowly, on some 2008 and early 2009 Civics, ask a shop to check the torque of the steering gearbox bolts.",
            "To replace the mount, a shop holds the engine up under the oil pan, takes out the upper torque rod and the bracket, and swaps the mount.",
        ),
        cautions = listOf(
            "Do not loosen the mount yourself without a proper engine support. The engine can drop.",
            "Keep your hands away from the drive belt, and keep the key out of the car while you look.",
            "The bulletin leaves out the Civic Hybrid.",
        ),
        source = "https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Rattles%20From%20Right%20Front%20Of%20Vehicle/",
    ),
    RepairGuide(
        id = "honda-k-series-oil-use-check",
        title = "Engine uses oil between changes",
        cars = listOf(
            hondaCar("Accord", 2008..2011, liters = 2.4),
            CarMatch("Acura", setOf("TSX"), 2009..2010, liters = 2.4),
            civicCar(2012..2012, 2.4),
            civicTypeR(2007..2010),
        ),
        signs = "The oil level drops well before the next change, with no puddle under the car, or the oil light flickers. On some Accords, " +
            "manual TSXs, and early 2012 Civic Sis, Honda found that the oil rings on the pistons stick or let oil past. No trouble code sets.",
        difficulty = Difficulty.Easy,
        time = "15 minutes to start, then a check at every fill-up",
        tools = listOf("Clean rag", "Flashlight", "Notebook or phone for the log"),
        parts = listOf("0W-20 engine oil for the Accord, the TSX, and the 2012 Civic Si. For a Type R, use the grade in its own manual. One Japanese shop that specializes in the sedan recommends 10W-40."),
        steps = listOf(
            "Park on level ground, turn the engine off, wait a few minutes, and read the dipstick twice.",
            "Look for a leak first. Check the edge of the valve cover, the front of the engine by the lowest pulley, and the ground under the car.",
            "Fill the oil to the upper mark, and do not go over it. Write down the mileage.",
            "Check the oil at every fill-up. Write down the mileage and how much oil you add.",
            "On an Accord or a TSX, ask a dealer whether the free software update for oil use was done. The updates were 11-049 for the Accord and 11-021 for the manual TSX. They stop the cold start from leaving deposits on the oil rings.",
            "You can look for the update yourself. It leaves a small punch mark above the VIN under the hood, over the fifth character on an Accord or the third on a TSX.",
            "Warm the engine up gently before you accelerate hard, and use Top Tier gas. Honda says that cold, hard acceleration with dirty fuel makes the deposits.",
            "On a 2012 Civic Si, slow down with the brakes more and with high engine speed less. Honda says that strong engine braking pulls oil past the rings.",
            "After about 1,000 miles, take the log to a dealer or a shop, and ask for an oil consumption test.",
            "On a Japanese Type R, one specialist shop says to think about an engine rebuild when the car uses half a liter to one liter in 1,000 kilometers.",
            "If the test shows high use on one of the other cars, Honda's repair is new pistons and rings. Honda allows about 14 hours of work on the Civic Si, so get a quote first. Honda's extra cover for some 2008 to 2011 Accords ended 8 years after the car was first sold.",
        ),
        cautions = listOf(
            "Never let the level fall below the lower mark. Low oil wears the engine and can set a VTEC code.",
            "If the oil light stays on, stop and turn the engine off.",
            "Some oil use is normal, and Honda's bulletins do not give a limit. The 2012 Civic Si bulletin covers early cars by VIN, and the TSX bulletin covers only the manual car.",
        ),
        source = "https://charm.li/Honda/2008/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Unusually%20High%20Oil%20Consumption%2C%20Low%20Oil%20Light%20ON/",
    ),
)
