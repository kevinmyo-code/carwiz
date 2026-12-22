package app.otto.garage.guide

import app.otto.garage.playbook.E36_BEFORE_OBD2
import app.otto.garage.playbook.E36_EXCEPT_THE_318TI
import app.otto.garage.playbook.E36_M3
import app.otto.garage.playbook.E36_SIXES

internal val BMW_E36_SERVICE_GUIDES = listOf(
    RepairGuide(
        id = "e36-crankshaft-sensor",
        title = "Crankshaft position sensor",
        cars = E36_SIXES + E36_M3,
        signs = "On E36 sixes, the crankshaft position sensor fails inside and turns on the check engine light, with P0335 or P1396. The engine can " +
            "also be hard to start.",
        difficulty = Difficulty.Moderate,
        time = "Plan 2 to 3 hours",
        tools = listOf(
            "Socket set with long extensions",
            "Torque wrench that reads low values",
            "Oil filter lid wrench or a large socket for the lid",
            "Flashlight and a clean rag",
            "Jack and jack stands, if you reach the sensor from below",
        ),
        parts = listOf(
            "Improved crankshaft sensor, BMW 12141709616",
            "O-ring for the sensor, BMW 12141748398",
            "Adapter harness, BMW 12514592703, if the car still has the first type of sensor",
            "New sensor bolt, because BMW replaces the coated one each time",
            "Two cable ties",
        ),
        steps = listOf(
            "Before you buy anything, call a BMW dealer with the VIN. Ask whether emissions recall 99E-A01 was done, and whether they still do it for free. On the E36 it covers the 323i and 328i built from June 1995 to December 1998, and the M3 built from January 1996 to December 1998.",
            "Let the engine go cold and switch the ignition off. Have the radio code ready, and disconnect the battery's negative cable, " +
                "because the cable at the starter is always live. Find the sensor on the engine block, below the starter. You can leave the air filter box in, but taking it out with the airflow sensor gives you more room.",
            "Look at the sensor. If a plug comes off the sensor itself, the improved type is already there, and it needs no adapter harness. If a cable " +
                "runs straight out of the sensor, it is the first type. BMW no longer sells that one, so you need the improved sensor and the harness.",
            "For the first type, follow its cable to the plug below the intake manifold. You do not have to remove the manifold. Take the lid off the oil filter housing to reach the plug, and cover the open housing at once with a clean rag.",
            "Unplug the sensor. Take out its one bolt, and pull the sensor out of the block.",
            "Fit the new sensor with its new O-ring, and tighten its new bolt to 10 newton meters.",
            "If the car already had the improved type, plug it in and skip the next two steps.",
            "Plug the adapter harness into the new sensor, and into the engine plug that the old sensor used. Then take the cover off the fuel rail and " +
                "unplug the VANOS solenoid at the front of the engine. The harness goes between that solenoid and its plug.",
            "Tie the harness to the VANOS oil line with the two cable ties. Leave it some slack, so that nothing pulls on it.",
            "Take the rag off, and refit the oil filter lid. BMW gives 25 newton meters for a lid that screws on. Refit everything else that you removed, and reconnect the battery.",
            "Clear the codes and start the engine. Look for oil at the filter lid, and see whether the code returns over the next few drives.",
        ),
        cautions = listOf(
            "Do not fit the improved sensor without the adapter harness on a car that had the first type. It needs 12 volts, and the old wiring gives it 5.",
            "The thick cable at the starter is live until the battery is disconnected. A tool that touches it to metal can burn you or start a fire.",
            "If you go under the car, it must sit on jack stands. Never work under it on a jack alone.",
            "Let nothing fall into the open oil filter housing.",
        ),
        source = "https://charm.li/BMW/1998/M3%20Coupe%20%28E36%29%20L6-3152cc%203.2L%20DOHC%20%28S52%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Recalls/Emissions/Recall%20-%20Crankshaft%20Position%20Sensor%20Redesigned/Overview/",
    ),
    RepairGuide(
        id = "e36-oil-filter-housing-gasket",
        title = "Oil filter housing gasket",
        cars = E36_SIXES + E36_M3,
        signs = "On E36 sixes, the gasket between the oil filter housing and the engine block shrinks and hardens with age, and then leaks oil. It is " +
            "one of the most common oil leaks on these engines.",
        difficulty = Difficulty.Hard,
        time = "Plan a day the first time",
        tools = listOf(
            "13, 16, and 19 millimeter sockets and wrenches",
            "8 millimeter hex key for the belt tensioner",
            "Fan nut wrench and a pulley holder, made for BMW fans",
            "Torque wrench",
            "Drain pan, rags, and degreaser",
        ),
        parts = listOf(
            "Oil filter housing gasket, BMW 11421719855",
            "Two new sealing washers for the VANOS oil line, BMW 07119963200",
            "Oil and an oil filter, if an oil change is due",
        ),
        steps = listOf(
            "Clean the area, run the engine, and look again. Make sure that the oil starts at the housing and not at the valve cover above it.",
            "Let the engine go cold and switch the ignition off. Have the radio code ready, and disconnect the battery's negative cable.",
            "Open the oil filter lid, so that the oil in the housing runs back into the pan. Take out the air filter box with the airflow sensor.",
            "Remove the fan. Its nut has a left-hand thread, so turn it clockwise to loosen it. Mark which way the belts run. Take off the " +
                "air conditioning belt, then turn the main belt's tensioner with the 8 millimeter hex key and take off that belt.",
            "Remove the alternator. Pry the cap off the idler pulley above it, and take out the long 16 millimeter bolt and the lower bolt. Unplug it, and undo the thick cable. Note where each wire goes.",
            "Unplug the oil pressure switch, and the oil temperature switch if there is one. Undo the VANOS oil line at the housing with a 19 millimeter wrench, and catch the oil.",
            "If the power steering tank or pump is in the way, unbolt it and set it aside. Leave its hoses connected.",
            "Put a pan underneath. Undo the 13 millimeter bolts of the housing. Six go into the block, and one goes to the power steering pump. Pull the housing off.",
            "Take the old gasket out. Clean both faces, and check that the small locating sleeves are straight and in place. Oil the new gasket lightly and press it into its groove.",
            "Fit the housing. Tighten its bolts evenly, side to side, to 22 newton meters. Refit the VANOS line with a new washer on each side of the fitting, to 32 newton meters.",
            "Refit the alternator. The small tab on the idler pulley has to sit in the slot on the alternator. Tighten both alternator bolts to the factory torque, and the nut on the thick cable to 13 newton meters. Refit the belts in their old direction, then the fan and the air filter box.",
            "Close the oil filter lid, reconnect the battery, and check the oil level. Run the engine and look for leaks, then check the level again.",
        ),
        cautions = listOf(
            "The alternator cable is live until the battery is disconnected. A tool that touches it to metal can burn you or start a fire.",
            "BMW says that a belt with power steering fluid on it must be replaced. Check the belts for oil and coolant too, and replace a belt that has soaked it up.",
            "Wipe up spilled oil, so that it cannot burn on the exhaust, and so that you can see a new leak.",
        ),
        source = "https://shiftbmw.com/model/e38/s52-m52-oil-filter-housing-gasket-repair",
    ),
    RepairGuide(
        id = "e36-rear-shock-mounts",
        title = "Rear shock mounts",
        cars = E36_EXCEPT_THE_318TI,
        signs = "On the E36, worn rear shock mounts squeak or let more shaking through from the back. From the wheel well, you can see the inner rubber " +
            "of the mount pulled down or torn loose.",
        difficulty = Difficulty.Moderate,
        time = "Plan an afternoon for both sides",
        tools = listOf(
            "Floor jack, a second jack or support for the trailing arm, and jack stands",
            "Lug wrench and a torque wrench",
            "Socket set, and a hex key to hold the shock rod",
            "Trim tool and a flashlight",
        ),
        parts = listOf(
            "Two rear shock mounts",
            "New seals that go between each mount and the body",
            "New locknuts: two for each mount and one for each shock rod",
            "Reinforcement plates for the mounts, if you want them or the car already has them",
        ),
        steps = listOf(
            "Take off the trim on the side of the trunk until you see the two nuts of the mount. On a convertible, they are under plastic caps in the compartment for the folded top.",
            "Block the front wheels. Raise the back of the car, set it on jack stands, and take the wheel off.",
            "Put the second jack or a stand under the trailing arm, and leave it there until the shock is back in. The shock keeps the arm from dropping too far, which can damage the axle shaft.",
            "Take out the large bolt at the bottom of the shock.",
            "In the trunk, undo the two nuts. Lift off the reinforcement plate if there is one. Lower the shock and its mount out of the car.",
            "Look closely at the metal around the holes, from above and below. If it is cracked or torn, stop and have a body shop repair it before you drive, because the shock can break through.",
            "Hold the shock rod with the hex key, and undo its top nut. Lay the parts out in order. Fit the new mount, and tighten the new nut to 14 newton meters.",
            "Put a new seal between the mount and the body. Lift the shock into place, refit the plate, and tighten the two new nuts to 24 newton meters.",
            "Fit the lower bolt with the thrust washer on the rubber facing the bolt head. Tighten it only until it is snug.",
            "Check that the axle shaft still sits fully in the differential. Refit the wheel, and lower the car.",
            "With the car's full weight on its wheels, tighten the lower bolt to 100 newton meters. Tighten it hanging, and the rubber stays twisted and wears early.",
            "Do the other side the same way. Refit the trim, and listen for noises on a short drive.",
        ),
        cautions = listOf(
            "The car must sit on jack stands. Never go under it, or reach in behind the wheel, with only a jack holding it.",
            "Do not raise the car any further, or take the support away, while the shock is out.",
            "14 newton meters is a light pull on a small wrench. Use a torque wrench that reads that low.",
            "The spring stays in the car for this job. If it moves out of its seat, stop and get help, because a squeezed spring can hurt you badly.",
        ),
        source = "https://www.fcpeuro.com/blog/bmw-e30-e31-e36-rear-shock-mount-replacement",
    ),
    RepairGuide(
        id = "e36-blink-codes",
        title = "Read the check engine blink codes on a 1992 to 1995 3 Series",
        cars = E36_BEFORE_OBD2,
        signs = "A US 3 Series from these years is too old for an OBD2 adapter, so the app cannot read its codes. The check engine light can blink " +
            "them instead. Use this when the light comes on, or when the car runs badly.",
        difficulty = Difficulty.Easy,
        time = "15 minutes",
        tools = listOf("Paper and a pen, or a phone to film the light"),
        parts = emptyList(),
        steps = listOf(
            "Park the car and set the parking brake. Turn the key to the run position, but do not start the engine.",
            "Within 5 seconds, press the gas pedal all the way to the floor and let it up again, 5 times.",
            "Watch the check engine light, and film it if you can. It stays on for about 5 seconds, goes out for a moment, and comes on again for about 2.5 seconds. After another short wait, the codes start.",
            "Each code has four digits. Count the flashes for one digit, wait through the pause of about 2.5 seconds, and count the next. One flash, two flashes, two flashes, one flash is code 1221. Write down every code.",
            "For sensors, use this list. 1215 is the airflow sensor. 1216 is the throttle position sensor. 1221 is the oxygen sensor. 1223 is coolant temperature. 1224 is intake air temperature.",
            "Code 1222 means that the engine runs too lean or too rich for the computer to correct. Look for air leaks and fuel trouble before you buy an oxygen sensor.",
            "For electrical parts, use this list. 1211 is the engine computer. 1231 is battery voltage. 1261 is the fuel pump relay. 1262 is the idle valve. 1263 is the fuel vapor purge valve. 1264 is the oxygen sensor heater.",
            "For injectors on a six, 1251 to 1256 are cylinders 1 to 6. On a four, 1251 is the pair for cylinders 1 and 3, and 1252 is the pair for 2 and 4.",
            "Some engine computers show more. 1225 and 1226 are knock sensors, 1243 is the crankshaft sensor, 1244 is the camshaft sensor, 1266 is VANOS, and 1271 to 1276 are the ignition coils for cylinders 1 to 6.",
            "1444 means that no fault is stored. 1000 marks the end of the list.",
            "For any code, check that the part's plug is clean and tight before you buy the part.",
            "Turn the key off. After a repair, the computer drops the old code by itself after 50 engine starts.",
        ),
        cautions = listOf(
            "1444 does not clear every part. BMW lists the crankshaft sensor signal, the ignition signal, and the computer's power and grounds among the things that this check can miss.",
            "Do not disconnect the battery to clear codes. BMW advises against it.",
            "If you count a code that is not on the list, run the check again and count again.",
        ),
        source = "https://charm.li/BMW/1995/325i%20%28E36%29%20L6-2494cc%202.5L%20DOHC%20%28M50%20TU%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Reading%20and%20Clearing%20Diagnostic%20Trouble%20Codes/Reading%20Diagnostic%20Trouble%20Codes/Diagnosis%20Without%20Diagnostic%20Analyzer/",
        runsTheEngine = false,
    ),
)
