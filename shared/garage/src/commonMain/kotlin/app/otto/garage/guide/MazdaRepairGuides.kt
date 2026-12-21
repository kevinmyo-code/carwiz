package app.otto.garage.guide

import app.otto.garage.playbook.miata

private const val READ_BLINKS =
    "Count the flashes of the check engine light. Long flashes are the tens and short flashes are the ones, so one long and five short is code 15. " +
        "Codes of nine or less have only short flashes. A longer dark pause comes before the next code or a repeat."

private const val SHARED_BLINK_CODES =
    "Match the number. 1 is the ignition signal, 8 the air flow meter, 9 the coolant temperature sensor, 10 the intake air temperature sensor, " +
        "12 the throttle position sensor, 14 the air pressure sensor, 15 or 17 the oxygen sensor signal, 26 the purge valve, and 34 the idle speed valve."

private const val BLINK_BOX =
    "Open the hood and find the small black plastic box on top of the left front shock tower, the driver's side on a US car. Its lid lists the terminal names."

private const val JACK_STANDS = "Never get under the car on a jack alone. Use jack stands on level ground."

internal val MAZDA_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "miata-blink-codes-1990-1993",
        title = "Read the blink codes on a 1990 to 1993 Miata",
        cars = listOf(miata(1990..1993)),
        signs = "These Miatas are older than OBD2, so no OBD2 adapter can read them. If the check engine light is on or was on, the car can " +
            "blink its stored codes at you with one jumper wire in the box under the hood.",
        difficulty = Difficulty.Easy,
        time = "15 minutes, plus the warm up",
        tools = listOf("A paper clip, unfolded, or a short piece of wire", "Paper and pencil"),
        parts = emptyList(),
        steps = listOf(
            "Run the engine until it is fully warm, then switch it off.",
            BLINK_BOX,
            "Open the lid and find the terminals marked TEN and GND. Check the names twice.",
            "Join TEN and GND with the paper clip. Touch no other terminal.",
            "Sit in the car and turn the key to ON without starting the engine.",
            READ_BLINKS,
            "Let the codes repeat, and write down every number.",
            "$SHARED_BLINK_CODES On these cars, 2 and 3 are the cam angle sensor signals.",
            "Turn the key off, take the paper clip out, and close the box.",
        ),
        cautions = listOf(
            "Only join TEN and GND. Bridging other terminals can blow a fuse or damage the car.",
            "Put the jumper in with the key off, and keep hands and sleeves clear of the hot engine.",
            "A code names a circuit, not a dead part. Check that sensor's plug and wires before you buy anything.",
        ),
        source = "https://miata.net/garage/faultcodes.html",
    ),
    RepairGuide(
        id = "miata-blink-codes-1994-1995",
        title = "Read the blink codes on a 1994 or 1995 Miata",
        cars = listOf(miata(1994..1995)),
        signs = "These Miatas are older than OBD2, so no OBD2 adapter can read them. If the check engine light is on or was on, the car can " +
            "blink its stored codes at you with one jumper wire in the box under the hood.",
        difficulty = Difficulty.Easy,
        time = "15 minutes",
        tools = listOf("A paper clip, unfolded, or a short piece of wire", "Paper and pencil", "Wrench for the battery terminal, to clear the codes"),
        parts = emptyList(),
        steps = listOf(
            "Switch the engine off.",
            BLINK_BOX,
            "Join the terminals marked TEN and GND with the paper clip. Touch no other terminal.",
            "Turn the key to ON without starting the engine.",
            READ_BLINKS,
            "Write down every number. If the light stays on without blinking, its wire is shorted to ground or the engine computer is bad.",
            "$SHARED_BLINK_CODES On these cars, 3 and 4 are the crank angle signals from the cam angle sensor.",
            "The rest are emission parts. 16 is the EGR sensor, 25 the fuel pressure control valve, 28 the EGR vacuum valve, and 29 the EGR vent valve.",
            "After the repair, clear the codes. With the key off, take the negative battery cable off for at least 5 seconds, then put it back.",
            "Turn the key to ON with the jumper still in, and check that no code blinks. Then turn the key off and take the jumper out.",
        ),
        cautions = listOf(
            "Only join TEN and GND. Bridging other terminals can blow a fuse or damage the car.",
            "Write the codes down before you disconnect the battery. It erases them, and it can reset or lock the radio.",
            "A code names a circuit, not a dead part. Check that sensor's plug and wires before you buy anything.",
        ),
        source = "https://www.mellens.net/mazda/Mazda-Miata-1994/tests_with_codes.pdf",
    ),
    RepairGuide(
        id = "miata-cam-angle-sensor-o-ring",
        title = "Cam angle sensor O-ring oil leak",
        cars = listOf(miata(1990..1997)),
        signs = "Oil runs down the back of the engine by the firewall and drips near the transmission. It looks like a rear main seal, but on " +
            "these cars it is often the small O-ring on the cam angle sensor at the back of the cylinder head.",
        difficulty = Difficulty.Moderate,
        time = "Under an hour, with tight access",
        tools = listOf("12 millimeter wrench or socket", "Soft pencil or paint marker", "Small knife or pick", "Mirror and flashlight", "Rags and clean engine oil"),
        parts = listOf("Cam angle sensor O-ring, 1 1/2 inches inside, 1 3/4 inches outside, and 1/8 inch thick"),
        steps = listOf(
            "Let the engine cool. Find the cam angle sensor on the back of the head by the firewall, and confirm the oil starts there.",
            "Unplug the sensor and move the nearby connectors aside. On a 1.8, you may also need to loosen the coil pack to reach it.",
            "Draw a line across the sensor body and the head, so it goes back in the same position. This position sets the ignition timing.",
            "Remove the 12 millimeter bolt. Do not turn the sensor.",
            "Slide the sensor straight back out. Mark how the drive tangs on its tip are turned.",
            "Cut off the old O-ring and wipe the groove and the hole clean.",
            "Oil the new O-ring and fit it in the groove without a twist.",
            "Line up the tangs with the slot in the cam. They fit only one way round. Slide the sensor in, and expect a few tries.",
            "Press until the sensor sits flush. If a gap stays, the tangs are not lined up, so back it out and try again.",
            "Line up your marks, tighten the bolt snugly, and plug everything back in.",
            "Start the engine, check for leaks and a smooth idle, and look again after a drive.",
        ),
        cautions = listOf(
            "Work on a cold engine. The heater hoses and the exhaust are close by.",
            "Never pull the sensor in with the bolt. If the tangs are not lined up, you can break it.",
            "If the marks were lost or the idle changed, have the ignition timing checked with a timing light.",
            "Pull the dipstick out first and tape over its hole. It can snap while you work past it.",
        ),
        source = "https://www.miata.net/garage/cas_oring.html",
    ),
    RepairGuide(
        id = "miata-coil-pack-1999-2000",
        title = "Ignition coil pack",
        cars = listOf(miata(1999..2000)),
        signs = "A misfire or a stumble under load that stays after new plugs and plug wires. The coil pack sits at the back of the engine, and " +
            "worn wires are the more common and cheaper cause, so change those first.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours, mostly for the hidden lower bolt",
        tools = listOf(
            "12 millimeter socket with an extension",
            "12 millimeter angled wrench",
            "Pliers",
            "Small screwdrivers",
            "Masking tape and a marker",
        ),
        parts = listOf("Ignition coil pack for the 1999 to 2000 Miata", "Plug wire set, if the old wires are worn"),
        steps = listOf(
            "Let the engine cool, then disconnect the negative battery cable.",
            "Label each plug wire and its place on the coil pack, and take a photo.",
            "Pull the wires off by their boots, not by the wire.",
            "Unclip the hoses and tubing that cross the coil pack, and unbolt the metal tube on the firewall if it blocks you.",
            "Remove the ground wire and the 12 millimeter bolts. The bottom bolt is the hard one. Reach it from the passenger side.",
            "Lift the coil pack out and unplug the two connectors on its back.",
            "Move the rubber bushing over to the new coil pack if yours has one.",
            "Plug in the two connectors as in your photo, then start all the bolts by hand before you tighten them.",
            "Refit the ground wire, the firewall tube, the clips, and each plug wire in its labeled place.",
            "Connect the battery and start the engine. The idle can be rough for the first ten minutes.",
        ),
        cautions = listOf(
            "Never touch the coil or the plug wires with the engine running. The voltage is dangerous.",
            "Plug wires in the wrong place cause a misfire that can damage the catalytic converter.",
            "Tighten the bolts to the factory torque.",
        ),
        source = "https://miata.net/garage/coilpack.html",
    ),
    RepairGuide(
        id = "miata-timing-belt-1-8",
        title = "Timing belt on the 1.8",
        cars = listOf(miata(1994..2005, liters = 1.8)),
        signs = "The manual says to replace it every 60,000 miles, though 1994 to 2000 cars sold in California and some other states had a longer interval. Do it now if the age of the belt is unknown, or if the belt is cracked, peeling, or wet with oil. " +
            "The water pump is right there, so it makes sense to replace it at the same time.",
        difficulty = Difficulty.Hard,
        time = "A full day the first time",
        tools = listOf(
            "Metric socket set and a torque wrench that reaches 123 foot pounds",
            "A tool to hold the crankshaft still",
            "Drain pan and funnel",
            "Paint marker",
            "Floor jack and jack stands",
        ),
        parts = listOf("Timing belt", "Tensioner and idler pulleys, if they feel rough or loose", "Valve cover gasket and silicone sealer", "Coolant"),
        steps = listOf(
            "With the engine cold, disconnect the negative battery cable and drain the coolant. Take photos as you go.",
            "Remove the strut bar, the intake pipe, the drive belts, the plug wires, the coils, the spark plugs, and the upper radiator hose. On 2001 and later cars, " +
                "the oil pipe and oil control valve case come off too.",
            "Unplug the cam and crank position sensors and move them aside, then remove the valve cover and the water pump pulley.",
            "Hold the crankshaft still. Remove the crank pulley and its toothed plate, then the center bolt and the pulley boss, and then the three belt covers.",
            "Turn the crank until its notch points straight up at the mark on the oil pump. The I on the intake cam gear and the E on the exhaust cam gear must meet their marks.",
            "Loosen the tensioner bolt, push the tensioner away from the belt, tighten it there, and slip the belt off. Do not turn the cams or the crank now.",
            "Spin the tensioner and idler by hand and replace any that feel rough. If you are doing the water pump, change it now.",
            "Fit the new belt counterclockwise: crank gear, idler, both cam gears, then the tensioner. Leave no slack between the crank, the idler, and the cams.",
            "Refit the pulley boss and turn the crank two turns the normal way, until the boss mark meets the tensioner set mark. Take the boss off again and check that the crank and cam marks still line up. If not, take the belt off and start again.",
            "Loosen the tensioner bolt so the spring sets the tension, then tighten it to 28 to 38 foot pounds. Refit the boss.",
            "Tighten the center bolt to 116 to 123 foot pounds. Turn the crank one and five sixths turns, and check that every timing mark lines up. If not, take the belt off and start again. Then press the belt with 22 pounds of force. It should move 0.35 to 0.45 inches.",
            "Refit the rest, with sealer at the six corners of the valve cover gasket. Fill the coolant, run the engine at 2,500 rpm for 5 minutes and 3,000 rpm for 5 minutes, let it cool, and top it up.",
        ),
        cautions = listOf(
            "Never open the cooling system hot.",
            "Never start the engine until you have turned it two full turns by hand and the marks line up. If it stops hard, do not force it.",
            JACK_STANDS,
            "On 2001 and later cars, the oil pipe and the oil control valve case have their own bolt order, torque, and O-ring. Use the factory manual for them.",
            "The water pump has its own steps and torque that this guide does not cover. Use the factory manual for it.",
            "Without a way to hold the crank and a big torque wrench, take it to a shop. The center bolt must be right.",
        ),
        source = "https://www.mellens.net/mazda/Mazda-Miata-1994/timing_belt.pdf",
    ),
    RepairGuide(
        id = "miata-clutch-slave-cylinder",
        title = "Clutch slave cylinder",
        cars = listOf(miata(1994..1997)),
        signs = "The clutch pedal goes soft or to the floor, gears grind, the clutch fluid keeps dropping, or fluid drips where the " +
            "transmission meets the engine. The slave cylinder is a known wear part on these cars.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf(
            "Floor jack and jack stands",
            "10 millimeter flare nut wrench",
            "Metric sockets",
            "Clear hose that fits the bleeder, and a bottle",
            "Safety glasses and rags",
            "A helper for the pedal",
        ),
        parts = listOf("Clutch slave cylinder", "Brake fluid of the type printed on the reservoir cap, from a new bottle"),
        steps = listOf(
            "Suck most of the old fluid out of the clutch reservoir with a syringe.",
            "Bleed the new cylinder on the bench. Pour in fluid until it runs through, open and close the bleeder once, and tip out the extra.",
            "Raise the car on jack stands and find the slave cylinder, low on the side of the engine where it meets the transmission, held by two bolts.",
            "Crack the metal line loose with the flare nut wrench while the cylinder is still bolted on. Then undo the line and plug it.",
            "Remove the two bolts and take the old cylinder off.",
            "Start the line by hand in the new cylinder, bolt the cylinder on, then tighten the line.",
            "Fill the reservoir. Put the hose on the bleeder with its other end under fluid in the bottle.",
            "Have your helper pump the pedal several times and hold it down. Open the bleeder, let the air and fluid out, and close it before the pedal comes up.",
            "Repeat until no more bubbles come out. Top up the reservoir every eight to ten presses, and never let it run dry.",
            "Tighten the bleeder, fill the reservoir, work the clutch, and look for leaks before you drive.",
        ),
        cautions = listOf(
            JACK_STANDS,
            "Brake fluid strips paint. Wipe up drips right away. Wear eye protection, since the fluid can spray.",
            "In rusty areas, buy a whole cylinder, not a rebuild kit.",
            "If the pedal still sinks after bleeding, the clutch master cylinder may be worn too.",
        ),
        source = "https://revlimiter.net/blog/2013/01/miata-clutch-master-slave-cyl",
    ),
    RepairGuide(
        id = "mx5-nc-spark-plugs",
        title = "Spark plugs on the 2.0",
        cars = listOf(miata(2006..2008, liters = 2.0)),
        signs = "A misfire, a rough idle, or plugs past their due date. The coils come out in this job too, so it is a good time to swap a " +
            "suspect coil to another cylinder.",
        difficulty = Difficulty.Easy,
        time = "About 1 hour",
        tools = listOf("Metric socket set", "Spark plug socket with an extension", "Torque wrench that reads low values", "Compressed air"),
        parts = listOf("4 spark plugs made for the 2.0 liter MX-5"),
        steps = listOf(
            "Let the engine cool. Remove the battery cover and disconnect the negative battery cable.",
            "Remove the plug hole plate on top of the engine, and the strut tower bar if your car has one.",
            "Unplug one coil and pull it straight up. Keep the coils in order.",
            "Blow any dirt out of the plug hole.",
            "Unscrew the plug and compare its tip with the others. An oily or sooty plug points to a problem in that cylinder.",
            "Check that the new plugs match the old ones in length and thread. Do not adjust their gap.",
            "Start the new plug by hand, then tighten it to 10 to 14 newton meters, which is 8 to 10 foot pounds.",
            "Press the coil back on and plug it in until it clicks. Do the other three the same way.",
            "Refit the bar, the plate, the battery cable, and the cover, then start the engine and listen for a smooth idle.",
        ),
        cautions = listOf(
            "Work on a cold engine. Hot aluminum threads strip easily.",
            "Do one cylinder at a time, so nothing falls into an open hole.",
            "The torque is low. Too much strips the threads in the head.",
        ),
        source = "https://2008-mx-5-wiring-diagram-and-workshop-manual.pages.dev/src/g5w01/html/id011845800400.html",
    ),
    RepairGuide(
        id = "mx5-nc-soft-top-drains",
        title = "Clean the soft top drains",
        cars = listOf(miata(2006..2009)),
        signs = "Wet carpet or water in the footwells after rain, or a musty smell. On 2006 to 2009 soft top cars, Mazda found that leaves " +
            "clog the drains behind the seats, so the water runs inside. This does not apply to the folding hardtop.",
        difficulty = Difficulty.Easy,
        time = "30 minutes",
        tools = listOf("Vacuum with a narrow nozzle", "A cardboard box, to hold the top half open", "Flashlight", "Small jug of water"),
        parts = emptyList(),
        steps = listOf(
            "Park on level ground. Open the top halfway and set the cardboard box behind it, so it stays up while you work.",
            "Vacuum the leaves and dirt from the gutter along the rear edge of the top, between the fabric and the body.",
            "Find the drain cover at the bottom of the gutter on each side, behind the seats. Vacuum the top of both drain filters.",
            "Put the top down and vacuum through the slits in the rear trim, where more leaves collect.",
            "Pour a little water slowly into each drain. It should run out only under the car, with none inside.",
            "If water backs up or comes inside, stop. The drain valve further down is blocked or out of place.",
            "Dry the carpet and the pad under it, or the smell will come back.",
            "Make this regular upkeep, and do it more often if you park under trees.",
        ),
        cautions = listOf(
            "Do not blow compressed air down the drains. It can push the older drain valves out of place.",
            "If the drain still leaks, a shop must take out the seat belt retractors to reach the valve. Leave that to a shop, since the belts must be refitted to the right torque.",
            "Ask a Mazda dealer about bulletin 09-046/10. It adds a filter, and cars built before November 20, 2006, also get improved drain valves.",
        ),
        source = "https://www.miata.net/garage/tsb/09-046-10.pdf",
    ),
)
