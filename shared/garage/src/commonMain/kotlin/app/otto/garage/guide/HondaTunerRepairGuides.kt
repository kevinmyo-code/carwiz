package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch
import app.otto.garage.playbook.acuraCar
import app.otto.garage.playbook.civicCar
import app.otto.garage.playbook.civicTypeR
import app.otto.garage.playbook.delSol

internal val K20_CIVICS = listOf(
    civicCar(2006..2011, 2.0),
    civicTypeR(2006..2011),
)

internal val EK9_TYPE_R = civicTypeR(1997..2000)

internal const val K20_SOURCE_LIMIT =
    "These steps come from Honda's manual for the American 2010 Civic Si. The Japanese Type R sedan uses the same K20 engine family, so " +
        "compare each part with your car as you go."

private const val IGNITION_SWITCH_RECALL =
    "On a 1998 to 2000 Civic or a 1998 or 1999 Accord, first ask a Honda dealer about recall 02V-120. A worn ignition switch can cut the " +
        "engine with no warning, and Honda replaces it for free."

internal const val OIL_ON_HOT_PARTS = "Work on a cold engine, and wipe up spilled oil before you start it. Oil on a hot exhaust can catch fire."

internal val HONDA_TUNER_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "honda-obd1-blink-codes",
        title = "Read the check engine blink codes on a 1992 to 1995 Civic",
        cars = listOf(civicCar(1992..1995), delSol(1993..1995)),
        signs = "A Civic or del Sol from these years is too old for an OBD2 adapter, so the app cannot read its codes. The check engine light " +
            "can blink them instead. Use this when the light comes on, or when the car runs badly.",
        difficulty = Difficulty.Easy,
        time = "15 minutes",
        tools = listOf("A short piece of wire or a paper clip", "A flashlight", "Paper and a pen, or a phone to film the light"),
        parts = emptyList(),
        steps = listOf(
            "With the key off, find the service check connector under the dash on the passenger side. It has two terminals. On a right-hand drive car, look on both sides.",
            "Join its two terminals with the wire. Leave the three-pin connector next to it alone, because that one is not for this test.",
            "Turn the key on, but do not start the engine. Watch the check engine light and film it if you can.",
            "Count the blinks. A long blink is ten and a short blink is one, so two long and two short blinks is code 22. Several codes blink one after another, then repeat. Count at least twice.",
            "For sensor codes, use this list. 1 is the oxygen sensor and 41 is its heater. 3 and 5 are the MAP sensor. 6 is coolant temperature, 7 is throttle position, 10 is intake air temperature, and 13 is barometric pressure. 48 is the oxygen sensor on the 1.5 liter Civic VX.",
            "For ignition codes, use this list. 4 is the crank sensor, 8 is the top dead center sensor, and 9 is the cylinder position sensor. All three sit inside the distributor. 15 is the ignition signal.",
            "For the rest, use this list. 0 is the engine computer. 12 is EGR. 14 is the idle air valve. 16 is an injector. 17 is the speed sensor. 19 is the automatic lock-up solenoid. 20 is the electric load detector. 21 is the VTEC solenoid. 22 is the VTEC oil pressure switch. 23 is the knock sensor. 43 is the fuel supply system.",
            "For code 22, check the oil level first. Then unplug the VTEC oil pressure switch with the engine off. Its two terminals should connect to each other. If they do not, replace the switch.",
            "For code 21, measure the VTEC solenoid from its terminal to ground. Expect 14 to 30 ohms.",
            "For any code, check that the part's plug is clean and tight before you buy the part.",
            "To clear the codes, turn the key off and pull the 7.5 amp BACK UP fuse from the under-hood fuse box for 10 seconds.",
            "Take the wire out, drive the car, and see whether the light returns.",
        ),
        cautions = listOf(
            "Take the wire out when you are done. The check engine light stays on while it is in.",
            "Pulling the BACK UP fuse also clears the radio presets and the clock.",
            "Not every engine uses every code. If you count a code that is not on the list, count again.",
            "An engine swap can change which codes the car reports, because they come from the engine computer that is fitted now.",
        ),
        source = "https://charm.li/Honda/1995/Civic%20Coupe%20L4-1.6L%20SOHC%20%28VTEC%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Reading%20and%20Clearing%20Diagnostic%20Trouble%20Codes/Reading%20Diagnostic%20Trouble%20Codes/",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "honda-vtec-solenoid-gasket",
        title = "VTEC solenoid gaskets and screen",
        cars = listOf(
            civicCar(1992..2000, 1.6),
            delSol(1993..1997, 1.6),
            EK9_TYPE_R,
            acuraCar("Integra", 1992..2001),
        ),
        signs = "Oil runs down the engine from the VTEC solenoid by the distributor, often far enough to look like a leaking oil pan or rear main " +
            "seal. Low oil from the leak, or sludge in the solenoid's screen, can also set P1259 or stop VTEC. Only VTEC engines have this part.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("Socket set and a torque wrench", "Brake cleaner and rags", "Flashlight", "Plastic scraper", "Paint marker"),
        parts = listOf(
            "VTEC solenoid to engine gasket with the built-in screen",
            "The figure-eight gasket under the solenoid's three-bolt base",
            "O-ring for the VTEC oil pressure switch",
            "Distributor O-ring, if oil is near the distributor",
        ),
        steps = listOf(
            "Check the oil level and top it up. Low oil is a very common cause of P1259.",
            "Clean the old oil off the engine, run it, and look again. Follow the fresh oil up to its highest point.",
            "With the engine cold, unplug the VTEC solenoid and the oil pressure switch.",
            "Unbolt the solenoid assembly from the engine. Catch the oil that runs out.",
            "Look at the fine screen in the gasket. Sludge there means the engine needs more frequent oil changes, not only a new screen.",
            "Take out the three bolts that hold the solenoid's triangular base, and replace the figure-eight gasket under it.",
            "Fit a new O-ring on the oil pressure switch.",
            "Clean both metal faces. Fit the new gasket with its screen dry, with no silicone sealer.",
            "Bolt the assembly back on, tighten the bolts evenly, and plug in both connectors.",
            "If oil was near the distributor, plan to change its O-ring too. First paint a line across its base and the engine, because its position sets the ignition timing.",
            "Unplug the distributor, take out its bolts, and slide it out. Oil the new O-ring, fit it, and slide the distributor back in. Its lugs fit only one way.",
            "Line up your paint marks and tighten the distributor bolts to 24 newton meters. Use 18 on a 1996 or newer single cam Civic or del Sol, and 22 on a 1992 or 1993 Integra.",
            "Start the engine, look for leaks, and check the oil level again. If the distributor came out, check the ignition timing with a timing light, or have a shop do it.",
        ),
        cautions = listOf(
            "Do not use silicone sealer. A loose piece can block the screen or an oil passage.",
            "Change all the seals at once. A second leak from the figure-eight gasket is a common reason the repair seems to fail.",
            OIL_ON_HOT_PARTS,
        ),
        source = "https://www.motor.com/magazine/pdfs/082010_04.pdf",
    ),
    RepairGuide(
        id = "honda-distributor-igniter",
        title = "Distributor cap, rotor, and igniter check",
        cars = listOf(
            civicCar(1992..2000),
            delSol(1993..1997),
            EK9_TYPE_R,
            CarMatch("Honda", setOf("Accord"), 1998..2002, liters = 2.3),
            acuraCar("Integra", 1992..2001),
        ),
        signs = "The engine misfires, idles rough, stalls, or now and then will not start, and these symptoms come and go. On 1996 and newer cars " +
            "P1381 can show too. Loose wire terminals inside the distributor cause many of these faults. $IGNITION_SWITCH_RECALL",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("Screwdrivers", "Small socket set", "Needle-nose pliers", "Flashlight", "Masking tape and a pen"),
        parts = listOf("Distributor cap and rotor, only if worn", "Igniter, only if the connections are good and the fault stays"),
        steps = listOf(
            "Turn the key off. Find the code for the radio, because some factory radios lock when they lose power. Then disconnect the negative battery cable.",
            "Label each spark plug wire, then take off the distributor cap with the wires still on it.",
            "Look inside the cap and at the rotor for cracks, rough or pitted terminals, and carbon. Replace them if you see damage.",
            "Take off the rotor and its cover so you can see the igniter, a small box held by two screws with push-on wires.",
            "Pull the wires off the igniter one at a time. Pinch each terminal slightly with the pliers so it grips.",
            "Push each terminal fully onto its own pin. Make sure it slides onto the pin and not beside it, under the clear boot.",
            "On coils inside the distributor, check that the wires on the coil's two screws do not move. Screws that are too long bottom out and leave the wire loose.",
            "If the car has P1381, check that the metal shield over the coil is there and sits right.",
            "Refit the cover, rotor, and cap, and put every plug wire back in its place.",
            "Reconnect the battery, clear any code, and drive. If the fault stays with good connections, have the igniter and coil tested before you buy a whole distributor. A new distributor needs its timing set with a timing light.",
        ),
        cautions = listOf(
            "The ignition makes a dangerous shock. Never touch the coil or plug wires with the engine cranking or running.",
            "Buy original-quality caps and rotors. Cheap ones often bring the fault back.",
            "Pinch the terminals gently. They break if you bend them.",
        ),
        source = "https://www.motor.com/magazine/pdfs/012008_04.pdf",
    ),
    RepairGuide(
        id = "honda-main-relay-no-start",
        title = "Main relay check for a Civic that cranks but will not start",
        cars = listOf(civicCar(1992..2000)),
        signs = "The engine cranks but does not start, often when the car is hot, then starts later as if nothing happened. The main relay powers " +
            "the engine computer and the fuel pump. If the engine starts and keeps running, the relay is good. $IGNITION_SWITCH_RECALL",
        difficulty = Difficulty.Moderate,
        time = "About 1 hour",
        tools = listOf("Socket set", "Multimeter", "12 volt battery and two jumper wires for the bench test"),
        parts = listOf("PGM-FI main relay, only if it fails"),
        steps = listOf(
            "When the car will not start, turn the key on without cranking and listen. The fuel pump should hum for about two seconds.",
            "If you hear no hum, turn the key off and on a few times. If the pump then runs and the car starts, suspect the main relay.",
            "Check the fuel pump and engine computer fuses before you remove anything.",
            "Turn the key off and find the main relay, under the left side of the dash on American cars. Unplug it and unbolt it.",
            "On a 1996 to 2000 car, look up the terminal positions in the source page. Ignore the numbers molded into the relay, because they do not match.",
            "Put battery positive on terminal 2 and negative on terminal 1. Terminals 5 and 4 should now connect.",
            "Put positive on terminal 5 and negative on terminal 3. Terminals 7 and 6 should now connect.",
            "Put positive on terminal 6 and negative on terminal 1. Terminals 5 and 4 should now connect.",
            "If any test fails, replace the relay. If all pass and the pump still does not run, have the wiring to the pump tested.",
            "On a 1992 to 1995 car, the terminals are numbered differently, so do not use these numbers. Use the manual for that year or have the relay tested.",
        ),
        cautions = listOf(
            "A relay that fails when hot can pass a cold test. Test it while the fault is there if you can.",
            "Do not let the battery wires touch each other during the bench test.",
        ),
        source = "https://charm.li/Honda/2000/Civic%20EX%20Coupe%20L4-1590cc%201.6L%20SOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Main%20Relay%20%28Computer%2FFuel%20System%29/Testing%20and%20Inspection/",
    ),
    RepairGuide(
        id = "honda-idle-air-valve-cleaning",
        title = "Clean the idle air control valve",
        cars = listOf(
            civicCar(1992..2000, 1.6),
            delSol(1993..1997, 1.6),
            EK9_TYPE_R,
            acuraCar("Integra", 1992..2001),
        ),
        signs = "The idle surges up and down, or gets rough when the headlights or air conditioning are on. Dirt in the idle air control valve, or " +
            "in its small screen, is a common cause on Hondas with a two-wire valve.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("Socket set and a torque wrench", "Pliers for the hose clips", "Throttle body or intake cleaner", "Rags", "Safety glasses"),
        parts = listOf("Idle air control valve gasket or O-rings", "Coolant, to top up what runs out"),
        steps = listOf(
            "Look for a vacuum leak first. A cracked hose or a loose intake manifold makes the same surging idle.",
            "Warm the engine up, let it idle, and turn on the headlights and the air conditioning. A rough idle only under load fits a dirty screen.",
            "Take off the intake air duct. With the engine idling, cover the small idle air passage in the throttle body with a strip of duct tape.",
            "If the surging stops, the idle air valve is probably stuck partly open with dirt.",
            "Stop the engine and let it cool for at least two hours, because two coolant hoses run to this valve on most of these engines. Put rags under it.",
            "Squeeze the clips, pull the two hoses off, and note which goes where. Unplug the valve and unbolt it from the intake manifold.",
            "Look for a small screen at the valve. Some valves have none.",
            "Spray cleaner through the valve and the screen until it runs clear, then let it dry.",
            "Refit the valve with a new gasket or O-rings and tighten its bolts to 22 newton meters. Refit the hoses and the plug, and top up the coolant.",
            "Have a helper hold the engine at 2,000 to 2,500 rpm with the duct off, and spray short bursts into the idle air passage.",
            "Refit the duct and drive the car until the engine runs clean. Watch the temperature gauge, because air left in the coolant can overheat the engine.",
        ),
        cautions = listOf(
            "Cleaner is flammable. Keep it off hot parts and away from sparks, and work outside.",
            "Keep hair, sleeves, and rags away from moving belts and the open throttle.",
            "Codes P1508, P1509, and P1519 are electrical. Cleaning may not fix them.",
            "If the idle still surges, older engines also have a fast idle valve that can stick.",
        ),
        source = "https://www.motor.com/magazine/pdfs/062000_07.pdf",
    ),
    RepairGuide(
        id = "honda-b-series-valve-adjustment",
        title = "Valve adjustment on a B16 or B18C twin cam VTEC engine",
        cars = listOf(
            civicCar(1992..2000, 1.6),
            delSol(1994..1997, 1.6),
            integraFour(1994..2001),
        ),
        signs = "The top of the engine ticks, or the engine misfires with P1399 and good spark plugs. This guide is only for the twin cam VTEC " +
            "engines, the B16 and the B18C. A single cam Civic and an Integra LS use other gaps and have their own guides.",
        difficulty = Difficulty.Hard,
        time = "2 to 3 hours",
        tools = listOf("Feeler gauges from 0.15 to 0.21 millimeters", "Wrench and screwdriver for the locknuts", "Socket set", "Torque wrench that reads to 177 newton meters", "Floor jack and jack stands"),
        parts = listOf("Valve cover gasket set", "Liquid gasket"),
        steps = listOf(
            "Read the valve cover first. It should say DOHC VTEC. If it does not, stop, because your engine needs other gaps.",
            "Let the engine cool until the cylinder head is below 100 degrees Fahrenheit, best after a night parked.",
            "Take off the spark plug wires and the valve cover.",
            "Turn the engine by the crank bolt, counterclockwise only, until the UP marks on both cam pulleys point up and the white mark on the crank pulley lines up. Cylinder 1 is now at the top.",
            "Check the cylinder 1 valves. The intake gap is 0.15 to 0.19 millimeters and the exhaust gap is 0.17 to 0.21 millimeters.",
            "If a gap is off, loosen its locknut and turn the screw until the gauge slides with a slight drag.",
            "Tighten the locknut to 20 newton meters while you hold the screw still, then check the gap again.",
            "Turn the crank 180 degrees counterclockwise and do cylinder 3.",
            "Turn it another 180 degrees counterclockwise and do cylinder 4.",
            "Turn it another 180 degrees counterclockwise and do cylinder 2.",
            "Tighten the crank pulley bolt to 177 newton meters.",
            "Fit the new gasket in the valve cover. Put a dab of liquid gasket at the eight corners of the cam cutouts, and fit the cover within five minutes.",
            "Tighten the cover nuts a little at a time, the middle four first and then the four corners, to 9.8 newton meters, about 7 foot pounds.",
            "Wait 30 minutes. Then refit the plug wires, start the engine, and look for oil leaks.",
        ),
        cautions = listOf(
            "Never adjust the valves on a warm engine. The gaps will be wrong.",
            "Turning the engine by the crank bolt can loosen it, so do not skip the final tightening.",
            "Never get under the car on a jack alone. Use jack stands.",
        ),
        source = "https://charm.li/Honda/2000/Civic%20Si%202Dr%20Coupe%20L4-1595cc%201.6L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Valve%20Clearance/Adjustments/",
    ),
    RepairGuide(
        id = "honda-k20-vtec-pressure-switch",
        title = "VTEC oil pressure switch on the K20 Civic Si and Type R",
        cars = K20_CIVICS,
        signs = "P2646 or P2647 is stored and VTEC does not come in, but the oil level is right. Honda calls this part the rocker arm oil " +
            "pressure switch.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("Socket set", "Torque wrench that reads 12 to 22 newton meters", "Clean rags"),
        parts = listOf("Rocker arm oil pressure switch", "O-ring for the switch", "Filter gasket for the rocker arm oil control valve"),
        steps = listOf(
            "Check the oil level and top it up. Clear the code and drive. Go on only if the code returns.",
            "With the engine cold, take off the cowl cover and the panel under it, at the base of the windshield.",
            "Unplug the two two-pin connectors at the rocker arm oil control valve.",
            "Take out the three bolts and lift the valve off. Catch the oil that runs out.",
            "Look at the filter in the gasket. If it is clogged, plan an oil and filter change too.",
            "Unbolt the cover on the valve and take out the switch.",
            "Fit the new switch with a new O-ring and tighten it to 22 newton meters.",
            "Refit the cover and tighten its bolt to 12 newton meters.",
            "Refit the valve with a new filter gasket and tighten its three bolts to 12 newton meters.",
            "Plug in both connectors and refit the cowl. Start the engine, look for leaks, and clear the code.",
        ),
        cautions = listOf(K20_SOURCE_LIMIT, OIL_ON_HOT_PARTS),
        source = "https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Timing%20Components/Variable%20Valve%20Timing/Variable%20Valve%20Timing%20Pressure%20Switch/Service%20and%20Repair/",
    ),
    RepairGuide(
        id = "honda-k20-vtc-strainer",
        title = "VTC strainer on the K20 Civic Si and Type R",
        cars = K20_CIVICS,
        signs = "P1009 is stored, sometimes with P0341. The VTC strainer is a small screen that keeps dirt out of the oil that moves the intake cam. " +
            "Honda checks it before the VTC solenoid valve and the actuator.",
        difficulty = Difficulty.Hard,
        time = "2 to 3 hours",
        tools = listOf("Belt tension release tool", "Socket set", "Torque wrench that reads 12 to 56 newton meters", "Brake cleaner and lint-free wipes", "Oil drain pan"),
        parts = listOf("Engine oil and oil filter", "O-ring for the VTC solenoid valve, if you remove the valve"),
        steps = listOf(
            "Check the oil level. If it is low or the oil is old, change the oil and filter, clear the code, and drive first.",
            "With the engine cold, note how the drive belt runs. Turn the auto-tensioner with the belt tool and take the belt off.",
            "Unbolt the idler pulley base.",
            "Take out the tensioner pulley bolt and the pulley, then unbolt the auto-tensioner.",
            "Take out the two bolts of the small cover behind it and pull out the VTC strainer.",
            "If the strainer is clogged, clean it, and replace the engine oil and the oil filter.",
            "If it is clean, take out the VTC solenoid valve and have it tested. Refit it with a new oiled O-ring and tighten its bolt to 12 newton meters.",
            "Refit the strainer and its cover, then the auto-tensioner with its bolts at 22 newton meters.",
            "Refit the tensioner pulley with its bolt at 56 newton meters, then the idler pulley base and the belt.",
            "Start the engine, look for leaks, and clear the code. Ask a shop to run the idle learn and the crank sensor learn, which Honda does after this repair.",
            "If the code returns with a clean strainer and a good valve, have a shop check the VTC actuator.",
        ),
        cautions = listOf(
            K20_SOURCE_LIMIT,
            "Keep fingers clear of the belt. The tensioner spring is strong.",
            "Do not wear cloth gloves when you handle the solenoid valve. Lint can jam it.",
            OIL_ON_HOT_PARTS,
        ),
        source = "https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1009/DTC%20Troubleshooting/",
    ),
)
