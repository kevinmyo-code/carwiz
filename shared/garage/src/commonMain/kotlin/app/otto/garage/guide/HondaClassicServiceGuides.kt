package app.otto.garage.guide

import app.otto.garage.playbook.acuraCar
import app.otto.garage.playbook.civicCar
import app.otto.garage.playbook.delSol

private val CIVICS_AND_NEWER_INTEGRAS = listOf(civicCar(1992..2000, 1.6), delSol(1993..1997, 1.6), integraFour(1994..2001))

private const val HOT_COOLANT = "Never open the radiator cap or take out a coolant part on a hot engine. Hot coolant sprays out and burns."

private const val BRAKE_FLUID_HARMS_PAINT = "Brake fluid damages paint and skin. Wear gloves, and rinse off a spill with water right away."

internal val HONDA_CLASSIC_SERVICE_GUIDES = listOf(
    RepairGuide(
        id = "honda-classic-thermostat-fan-switch",
        title = "Overheating check, with the thermostat and the radiator fan switch",
        cars = CIVICS_AND_NEWER_INTEGRAS,
        signs = "The gauge climbs in traffic or jumps to H and drops again, or the engine warms up slowly and stays cool. A bad fan switch lets it run " +
            "hot with no code. Honda named that switch for 2000 and 2001 Civics whose gauge jumps to H now and then.",
        difficulty = Difficulty.Moderate,
        time = "2 to 3 hours",
        tools = listOf("Socket set and a torque wrench", "Drain pan", "Multimeter", "An old pot and a thermometer that you will not cook with again", "Funnel"),
        parts = listOf("Thermostat and its rubber seal", "Radiator fan switch and its O-ring, only if it fails", "Honda coolant, or an equal type, mixed half and half with water"),
        steps = listOf(
            "With the engine cold, take the radiator cap off and look at the level. If it is low, look for a leak first, because low coolant also makes the gauge jump.",
            "Put the cap back, turn the air conditioning off, and let the engine idle until it is hot. The radiator fan should come on before the gauge passes its normal place. If the gauge climbs and the fan stays off, stop the engine.",
            "Check the fan's fuse. Then let the engine cool completely, best overnight.",
            "Open the radiator drain and catch the coolant. Unplug the fan switch in the thermostat cover and unscrew it.",
            "Hang the switch in a pot of water with the meter on its two terminals, and heat the water. On a 1996 to 2000 Civic it should connect between 196 and 203 degrees Fahrenheit, and open again 5 to 15 degrees lower. Replace it if it does not.",
            "Take the thermostat cover off and lift the thermostat out. If it is open at room temperature, replace it.",
            "Heat it in the water too. It should start to open between 169 and 176 degrees Fahrenheit and be fully open by 194, at least 8 millimeters wide.",
            "Fit the thermostat with a new rubber seal and with its small pin at the top. On a 1996 or newer car, tighten the cover bolts to 12 newton meters. On an older one, use 10.",
            "Fit the fan switch with a new O-ring, plug it in, and close the drain.",
            "Set the heater to full hot and fill the radiator slowly up to the base of its neck. On a 1992 to 1995 Civic, open the bleed bolt by the upper hose while you fill, and close it when no more bubbles come out.",
            "With the cap loose, let the engine idle until the fan has come on twice. Then stop it, let it cool, top it up, and tighten the cap.",
            "Drive it, and watch the gauge and look for leaks. Check the level again the next morning.",
        ),
        cautions = listOf(
            HOT_COOLANT,
            "If the gauge reaches the red, stop the car. Driving on can ruin the engine.",
            "The fan can start by itself. Keep hands and sleeves away from it.",
            "Coolant is poison, and it tastes sweet to pets. Catch it, and never leave it out.",
            "If the coolant level keeps dropping with no leak to see, have the head gasket tested.",
        ),
        source = "https://charm.li/Honda/2000/Civic%20EX%20Coupe%20L4-1590cc%201.6L%20SOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Radiator%20Cooling%20Fan/Radiator%20Cooling%20Fan%20Temperature%20Sensor%20%2F%20Switch/Testing%20and%20Inspection/",
    ),
    RepairGuide(
        id = "honda-classic-manual-gearbox-fluid",
        title = "Manual gearbox fluid on a 1990s Civic, del Sol, or Integra",
        cars = CIVICS_AND_NEWER_INTEGRAS,
        signs = "The shifter feels stiff or notchy, or nobody knows when the gearbox fluid was last changed. This is for a manual gearbox only.",
        difficulty = Difficulty.Easy,
        time = "About 1 hour",
        tools = listOf("Socket set", "Torque wrench", "Drain pan", "Funnel with a long hose", "Floor jack and jack stands"),
        parts = listOf("Honda manual transmission fluid, 2.5 quarts", "Two new sealing washers"),
        steps = listOf(
            "Drive for a few minutes so the fluid drains well, then turn the engine off.",
            "Raise the whole car level on four jack stands, because the level is measured at the fill hole.",
            "Loosen the fill plug on the side of the gearbox first. If it will not move, stop, because you could not fill the gearbox again.",
            "Take out the drain plug, let the fluid run into the pan, and look for metal pieces. Fine gray paste is normal wear, but chips are not.",
            "Fit the drain plug with a new washer and tighten it to 29 foot pounds.",
            "Fill through the fill hole until fluid just runs back out. A D16 gearbox takes about 1.9 quarts, and a B16 or B18 gearbox takes about 2.3.",
            "Fit the fill plug with a new washer and tighten it to 33 foot pounds.",
            "Lower the car, drive it, and look for drips.",
        ),
        cautions = listOf(
            JACK_STANDS_ONLY,
            "The 1992 to 1995 owner's books call for 10W-30 or 10W-40 engine oil here. For 1996 and newer, Honda allows engine oil only for a short time, because the shifter gets stiffer.",
            "After a gearbox swap, go by the level at the fill hole and not by the amount.",
        ),
        source = "https://charm.li/Honda/2000/Civic%20EX%20Coupe%20L4-1590cc%201.6L%20SOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Manual%20Transmission%2FTransaxle/Fluid%20-%20M%2FT/Service%20and%20Repair/",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "honda-classic-clutch-hydraulics",
        title = "Clutch pedal sinks or feels soft",
        cars = CIVICS_AND_NEWER_INTEGRAS,
        signs = "The clutch pedal sinks, feels spongy, or stays down, or gears grind going in. The clutch works by fluid pressure, and an old master or slave " +
            "cylinder leaks. Acura found worn master cylinder seals that leak inside the car on 1994 to 2001 Integras.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("Flare nut wrench", "Socket set and a torque wrench", "Clear hose and a bottle", "Flashlight", "Floor jack and jack stands", "A helper"),
        parts = listOf("Clutch slave cylinder or master cylinder, whichever leaks", "Fresh DOT 3 or DOT 4 brake fluid"),
        steps = listOf(
            "Look at the clutch fluid reservoir under the hood. If the level is low, the fluid went somewhere, because the clutch does not use it up.",
            "Inside the car, look and feel along the rod above the clutch pedal, and at the carpet below. Wet there means the master cylinder leaks.",
            "Find the slave cylinder on the front of the gearbox, where the clutch hose ends. Peel its rubber boot back a little. Wet inside means the slave cylinder leaks.",
            "If both are dry, bleed the clutch first, because air in the line also makes the pedal soft. Go to the bleeding steps.",
            "To change the slave cylinder, cover the paint, undo its line with the flare nut wrench, and plug the line.",
            "Take out its two bolts, move the boot and rod to the new cylinder, and bolt it on at 16 foot pounds. Reconnect the line.",
            "For a leaking master cylinder, Acura replaces it together with the fluid line that joins it. Follow the factory steps, because that job is under the dash.",
            "To bleed, fill the reservoir and push the clear hose onto the slave cylinder's bleed screw, with its other end in a bottle of fluid.",
            "Open the screw. Have the helper pump the pedal slowly until no more bubbles come out, and keep the reservoir filled.",
            "Close the bleed screw to 7 foot pounds, top up the reservoir, and check for leaks with the pedal held down.",
        ),
        cautions = listOf(
            BRAKE_FLUID_HARMS_PAINT,
            "Use DOT 3 brake fluid, which Honda recommends, or DOT 4, from a freshly opened bottle. Oil or any other fluid ruins the seals.",
            JACK_STANDS_ONLY,
            "A pedal that is firm while the clutch still slips or drags points to the clutch itself, not to the fluid.",
        ),
        source = "https://charm.li/Acura/2000/Integra%20GS-R%20Coupe%20L4-1797cc%201.8L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Clutch%20Master%20Cylinder%20-%20Fluid%20Leakage/",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "honda-classic-rear-clunk",
        title = "Clunk or squeak from the rear over bumps",
        cars = listOf(civicCar(1992..2000), delSol(1993..1997), acuraCar("Integra", 1990..2001)),
        signs = "The rear clunks or squeaks over bumps. Honda and Acura traced this on these cars to a broken rear trailing arm bushing, the big rubber " +
            "mount at the front of each rear arm. No code shows for it.",
        difficulty = Difficulty.Moderate,
        time = "30 minutes to check",
        tools = listOf("Floor jack and jack stands", "Wheel chocks", "Flashlight", "Pry bar"),
        parts = listOf("Rear trailing arm bushings, if they are broken. Honda part 52385-SR3-000 fits the Civic, the del Sol, and the 1994 and newer Integra"),
        steps = listOf(
            "Empty the trunk and the spare wheel well, and drive over the same bump again. Loose tools make the same noise.",
            "Chock the front wheels, raise the rear, and set it on jack stands.",
            "Follow each rear arm forward from the wheel to where it bolts to the body. The big round bushing sits there.",
            "Look at the rubber with the flashlight. Cracked or torn rubber points to a worn bushing.",
            "Push gently on the arm with the pry bar and watch the bushing. Compare left with right.",
            "Look at the shock absorbers and the other rear arms for loose bolts and torn rubber too.",
            "If a bushing is broken, have a shop fit new ones, best on both sides. The arm comes off, the bushing goes in with a hydraulic press or a special tool at a set angle and depth, and the brakes need bleeding afterward.",
            "Have the wheel alignment checked after the repair.",
        ),
        cautions = listOf(JACK_STANDS_ONLY, "Do not press the bushing out in a vise or with a hammer. It takes a hydraulic press or the special tool for it."),
        source = "https://charm.li/Honda/2000/Civic%20Si%202Dr%20Coupe%20L4-1595cc%201.6L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Suspension%20-%20Rear%20Suspension%20Clunk%2FSqueak%20On%20Bumps/",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "honda-obd1-computer-in-obd2-car",
        title = "The adapter finds no engine computer on a 1996 or newer Civic, del Sol, or Integra",
        cars = listOf(civicCar(1996..2000), delSol(1996..1997), integraFour(1996..2001)),
        signs = "The adapter lights up in the port, but the app cannot reach the engine computer. Tuned cars from these years often have an older " +
            "1992 to 1995 computer, such as a P28, on an adapter harness. That computer does not speak OBD2, so no OBD2 adapter can read it.",
        difficulty = Difficulty.Easy,
        time = "15 minutes",
        tools = listOf("A flashlight", "A short piece of wire or a paper clip", "A phone to film the light"),
        parts = emptyList(),
        steps = listOf(
            "Check that the adapter's own light is on. If it is dark, the port has no power, so check the fuses first.",
            "Turn the key fully on and try again. If the adapter reads other cars but not this one, go on.",
            "Ask the owner whether the engine or its computer was ever changed or tuned.",
            "With the key off, look at the engine computer behind the trim at the passenger's feet. An extra short harness between the computer and the car's plugs means a swap.",
            "Read the label on the computer. P28 is an older computer that tuners often use, and P30, P61, and P72 can be. A stock 1996 or newer GS-R computer can also say P72, so trust the extra harness more than the label.",
            "With an older computer, use its blink codes. Join the two terminals of the two-pin service connector under the passenger side of the dash, turn the key on without starting, and count the blinks of the check engine light.",
            "If the light stays on without a blink, the computer has no stored code. If it never lights at all, the bulb or the adapter harness may be at fault.",
            "Take the wire out when you are done. For live readings, ask the tuner which software the computer was made for.",
        ),
        cautions = listOf(
            "Join only the two-pin service connector. Never put a wire in a yellow plug, because yellow plugs belong to the airbags.",
            "A car with a swapped computer usually cannot pass an emissions test that plugs into the port.",
        ),
        source = "https://honda-tech.com/forums/tech-misc-15/obd2b-obd1-scan-tool-cannot-communicate-2406211/",
        runsTheEngine = false,
    ),
)
