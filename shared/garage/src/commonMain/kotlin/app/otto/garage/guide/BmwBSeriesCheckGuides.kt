package app.otto.garage.guide

import app.otto.garage.playbook.B46_B48_CARS
import app.otto.garage.playbook.B58_CARS
import app.otto.garage.playbook.CarMatch
import app.otto.garage.playbook.madeIn
import app.otto.garage.playbook.named

private val B_SERIES_CARS = B46_B48_CARS + B58_CARS
private val X1_X2_AND_GRAN_COUPE = B46_B48_CARS.named("X1", "X2", "228i", "228", "M235i", "M235")
private val FROZEN_STARTER_CARS = B_SERIES_CARS.named("230i", "330i", "430i", "530i", "M240i", "340i", "440i", "540i", "740i", "740Li", "X3", "X4", "Z4")
    .madeIn(2016..2019)
private val ATX13_TRANSFER_CASE_CARS = B46_B48_CARS.named("330i").madeIn(2019..2020).onlyXDrive() +
    B_SERIES_CARS.named("530i", "540i", "740i", "740Li", "840i").madeIn(2016..2020).onlyXDrive() +
    B_SERIES_CARS.named("M340i", "X3", "X4", "X5", "X6", "X7").madeIn(2018..2020)
private val CORRODED_LEVEL_SENSOR_CARS = B_SERIES_CARS.named("X3", "X4", "X5", "X6", "X7").madeIn(2018..2022)
private val FLAT_BATTERY_CARS = B_SERIES_CARS.named("X3", "X4").madeIn(2021..2021) +
    B_SERIES_CARS.named("330i", "M340i", "740i", "740Li", "X7").madeIn(2021..2022) + B_SERIES_CARS.named("230i", "M240i").madeIn(2022..2022) +
    B_SERIES_CARS.named("430i", "M440i", "530i", "540i", "X5", "X6").madeIn(2021..2023)

private fun List<CarMatch>.onlyXDrive(): List<CarMatch> = mapNotNull { match ->
    val kept = match.models.filter { it.endsWith(" xDrive") }.toSet()
    if (kept.isEmpty()) null else match.copy(models = kept)
}

internal val BMW_B_SERIES_CHECK_GUIDES: List<RepairGuide> = listOf(
    RepairGuide(
        id = "bseries-engine-link-creak",
        title = "Creak from the lower engine link",
        cars = X1_X2_AND_GRAN_COUPE.madeIn(2016..2022),
        signs = "A creak or a drone from low in the engine bay when you pull away from a stop, or when you lift off the gas and get " +
            "back on it. BMW traced it to the lower engine link, a short arm that stops the engine from rocking. Its rubber " +
            "bushing works loose, and the metal rubs on the oil pan.",
        difficulty = Difficulty.Moderate,
        time = "No time given",
        tools = listOf(
            "Ramps, or a jack and jack stands",
            "Bright flashlight",
            "Small ruler with millimeters",
            "Torx bits or sockets for the panel under the engine",
            "Torque wrench, if you replace the link",
        ),
        parts = listOf("Lower engine link for your VIN, index 02 or higher, only if yours fails the check"),
        steps = listOf(
            "In a quiet, empty lot, pull away gently from a stop a few times, then lift off and get back on the gas. Note when it creaks.",
            "Park on level ground, set the parking brake, and let the engine and exhaust cool down.",
            "Raise the front on ramps or jack stands, and take off the panel under the engine if it blocks your view.",
            "Find the link: a short aluminum arm from the bottom of the engine to the subframe, the metal frame under it.",
            "Look at the engine end. A gap of up to 2 millimeters in the bushing is normal. Metal that touches or has rubbed the oil pan is not.",
            "Look at the subframe end. Cracks up to 10 millimeters long are normal. A gap beside the rubber is normal too. A longer crack, or rubber that has torn apart, means a new link.",
            "If neither end fails, leave the link alone and look for the noise somewhere else.",
            "If it fails, fit a link with index 02 or higher. Use the factory torque, and new bolts where BMW calls for them.",
            "Refit the panel, lower the car, and repeat the same slow drive.",
        ),
        cautions = listOf(
            "Never work under a car held up only by a jack.",
            "Look for wetness where the link rubbed. If the oil pan leaks or has a deep groove, take it to a shop.",
            "The link helps hold the engine. If you're not sure how to support the engine, have a shop swap it.",
        ),
        source = "https://static.nhtsa.gov/odi/tsbs/2022/MC-10228427-9999.pdf",
    ),
    RepairGuide(
        id = "bseries-wet-passenger-footwell",
        title = "Wet carpet or musty smell in the passenger footwell",
        cars = X1_X2_AND_GRAN_COUPE.madeIn(2016..2021),
        signs = "The front carpet is damp or the cabin smells musty, most of all after you use the air conditioning. BMW found two " +
            "causes on these cars. The drain hose for the air conditioning gets blocked or was fitted wrong, or a cover next " +
            "to the cabin filter was not seated.",
        difficulty = Difficulty.Moderate,
        time = "No time given",
        tools = listOf(
            "Plastic trim tools",
            "Screwdriver or Torx bits for the filter cover. Check yours",
            "Flashlight",
            "Towels",
        ),
        parts = listOf(
            "None for the check",
            "If the drain hose is bad: BMW 64119262789 or 64119139887, matched to your VIN, and retaining ring 64119262790 if the old one is damaged",
        ),
        steps = listOf(
            "Touch the liquid. Clear water with no smell fits this. If it's sticky, colored, or sweet, it's coolant, so stop here.",
            "Take the cabin filter out from the passenger side. Next to it, find the cover of the fresh air intake and its two screws.",
            "Loosen both screws. Press the cover fully home with your fingers, and hold it there. Tighten the screw next to the filter slot first, then the other one.",
            "Refit the filter. Then take off the trim panel on the passenger side of the center console, down in the footwell.",
            "Press the carpet down with a plastic lever until you see the drain hose where it leaves the air box.",
            "Look at the top of the hose. It should sit flat, parallel to the floor. Loose, tilted, twisted, or folded means it needs replacing.",
            "Park outside and run the air conditioning on a warm, humid day. Water should drip under the car, and none should come inside.",
            "If the hose is bad, or little water drips outside, have a shop do the rest. The heat shield and the exhaust have to come loose under the car to reach it.",
            "Show the shop BMW bulletin SI B64 04 16. BMW cuts a slit about 30 millimeters long in the lower end of the hose, so the heat shield can't block it.",
            "Refit the trim. Once the leak is fixed, run the heater on its hottest setting for 15 to 20 minutes to help dry the carpet.",
        ),
        cautions = listOf(
            "The airbag wiring runs near this trim. Don't unplug or pull on any yellow connector.",
            "Lift the mat and dry the padding too, because water trapped under it keeps smelling.",
            "The filter cover fix is for cars built up to October 20, 2020.",
            "A blocked sunroof drain or a door seal can also wet the carpet. If it only happens after rain, look there.",
        ),
        source = "https://static.nhtsa.gov/odi/tsbs/2022/MC-10212525-9999.pdf",
    ),
    RepairGuide(
        id = "bseries-no-start-below-freezing",
        title = "No start below freezing, fine once it warms up",
        cars = FROZEN_STARTER_CARS,
        signs = "Below freezing, you press start and the starter does nothing. The screen says it's not possible to start the engine. " +
            "Once the car warms up, it starts as if nothing happened. BMW found that ice forms on the contacts inside the " +
            "starter on cars built through February 2019. The battery is not the cause.",
        difficulty = Difficulty.Easy,
        time = "No time given",
        tools = listOf("Phone, to take a photo of the message"),
        parts = listOf("None for the check. The fix is a revised starter for your VIN"),
        steps = listOf(
            "When it won't start, take a photo of the message and note the temperature outside.",
            "Listen as you press start. If the engine turns over but won't catch, this is a different problem.",
            "Look at the lights. If they're dim or go out when you press start, check the battery first.",
            "Read the build date on the label in the driver's door opening. BMW's bulletin covers cars built through the end of February 2019.",
            "Give a BMW dealer your VIN and ask about any open starter recall. On a 2019 330i or Z4, recall 25V-636 replaces the starter for free.",
            "Wait until the whole car has warmed above freezing, such as later in the day, and try again. If it starts right away, this fits.",
            "If no recall is open, have a shop read the codes. Look for 930730, 804095, or 33AE00, all about the starter's supply.",
            "Show the shop BMW bulletin SI B12 03 19. The fix is a revised starter, and the shop picks it by the brand and index on the old one.",
        ),
        cautions = listOf(
            "Don't keep pressing start when nothing happens.",
            "If recall 25V-636 is open on your car, park outside and away from buildings until it's done. That starter can overheat.",
            "Don't let anyone sell you a battery for this until they've tested yours.",
        ),
        source = "https://static.nhtsa.gov/odi/tsbs/2019/MC-10170572-9999.pdf",
    ),
    RepairGuide(
        id = "bseries-xdrive-shudder-tires",
        title = "Shudder in turns or at low speed, all-wheel drive",
        cars = ATX13_TRANSFER_CASE_CARS,
        signs = "An all-wheel-drive car jerks or shudders when you turn or speed up from low speed, or on a light, steady throttle, and " +
            "no warning light comes on. BMW says to check the tires before anyone touches the transfer case, because " +
            "mismatched or uneven tires keep the all-wheel drive engaged.",
        difficulty = Difficulty.Easy,
        time = "No time given",
        tools = listOf("Tread depth gauge", "Tire pressure gauge", "Flashlight"),
        parts = listOf("None for the check"),
        steps = listOf(
            "Check for warning lights. If one is on, scan the car first, because this check is for a shudder with no light.",
            "Read the tire sizes on the label in the driver's door opening. Compare them with the size on the side of each tire.",
            "Check that all four tires are the same brand and model, and the type BMW lists for the car.",
            "If the rear tires are wider than the fronts, make sure nobody put a front tire on the back or a back one on the front.",
            "Measure the tread on every tire at the inner edge, the middle, and the outer edge. Write down all twelve numbers.",
            "Look for one tire that is far more worn than the rest. One badly worn tire is enough to keep all-wheel drive engaged.",
            "Set the pressures to the door label, with the tires cold.",
            "Fix any tire problem, then drive the same turns again.",
            "If it still shudders, ask a BMW shop to switch the all-wheel drive off with the BMW scanner and test drive it. If the shudder stops, the transfer case needs its oil changed and a calibration.",
        ),
        cautions = listOf(
            "Don't unplug the transfer case to test it. BMW no longer allows that on these cars.",
            "The oil change is a shop job. A crossmember comes out, and the BMW scanner has to calibrate the transfer case after.",
            "After the oil change, the shudder can take up to 125 miles to fade.",
            "New tires may not end it, because BMW says the trouble can date from the old ones.",
        ),
        source = "https://static.nhtsa.gov/odi/tsbs/2020/MC-10176367-9999.pdf",
    ),
    RepairGuide(
        id = "bseries-false-low-coolant-message",
        title = "Top up coolant message with a good level",
        cars = CORRODED_LEVEL_SENSOR_CARS,
        signs = "The car says to top up the coolant, but the level is fine with the engine cold. On these cars built up to August 2022, " +
            "BMW found corrosion on the pins of the level sensor in the coolant tank. Always check the real level first.",
        difficulty = Difficulty.Easy,
        time = "No time given",
        tools = listOf("Flashlight", "Small inspection mirror", "Gloves"),
        parts = listOf(
            "None for the check",
            "If the pins are corroded: a coolant tank for your VIN and BMW wiring repair kit 61119289009 or 61119312324",
        ),
        steps = listOf(
            "Let the car sit overnight on level ground, so the engine is fully cold.",
            "Open the hood and find the coolant tank. If there's a second, smaller tank, look at that one too.",
            "Compare the level with the marks. If they're inside the filler neck, open the cap slowly, and only with the engine fully cold.",
            "If it's low, the message is right. Top up with the coolant BMW lists for your car, and look for the leak instead.",
            "If the level is good, find the plug on the level sensor in the tank.",
            "Switch the car off, unplug the sensor, and use the mirror to look at the pins on both sides for green or white crust.",
            "If they're clean, plug it back in until it clicks. Then have a shop test the sensor and its wiring.",
            "If they're corroded, BMW fits a new tank and a new connector on the wiring. Cleaning the pins is not BMW's fix.",
            "After any work, check the level cold again the next morning, and look for the message.",
        ),
        cautions = listOf(
            "Never open the coolant tank on a hot engine. It can spray and scald you.",
            "If the temperature climbs or steam shows, stop the engine, whatever the level looked like.",
            "If the message shows up only at 5 degrees Fahrenheit or colder, look for a leak at the quick connectors on the coolant hoses. BMW found those on cars built up to March 2019.",
            "Coolant is poisonous to pets and children. Wipe up every drop.",
        ),
        source = "https://static.nhtsa.gov/odi/tsbs/2024/MC-10249425-0001.pdf",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "bseries-battery-goes-flat",
        title = "Battery that keeps going flat while parked",
        cars = FLAT_BATTERY_CARS,
        signs = "The 12-volt battery goes flat while the car is parked, or the car won't wake up in the morning. On many of these cars BMW found " +
            "software that keeps the transmission's computer awake after you switch off. There is a free recall for many of " +
            "them, so check that before you buy a battery.",
        difficulty = Difficulty.Easy,
        time = "No time given",
        tools = listOf("Battery charger that suits your battery type", "Phone"),
        parts = listOf("None for the check"),
        steps = listOf(
            "Unplug anything you added, such as a dash camera, a phone charger, or a scan adapter, and see if the battery still goes flat.",
            "Charge the battery fully, at the charging points in your owner's manual. Keep the hood open while it charges, because a 48-volt battery can't charge with the hood closed.",
            "Read the build date on the label in the driver's door opening.",
            "Give a BMW dealer your VIN and ask if emissions recall 23E-A01 is open. It reprograms the transmission's computer for free.",
            "Don't rely on the government recall site for this one. It doesn't list emissions recalls.",
            "If a red battery message came up on a 2021 car, ask about emissions recall 21E-A01 too. It covers the 12-volt battery's own software.",
            "If neither recall is open, ask the shop to look for code 80402F, and show them BMW bulletin SI B61 01 23. It covers cars with the energy recovery option, 1CE, and the fix is the same kind of software update.",
            "If the software is current, have the battery tested, and have the shop measure what draws power while the car sleeps.",
            "If the battery failed the test, fit the same type and size. Have it registered only after the cause is found, because registering it erases the power history the shop needs.",
        ),
        cautions = listOf(
            "Take off rings and metal watch bands before you touch the battery, and keep sparks away from it.",
            "Some of these cars also have a 48-volt battery. Leave that one to a shop.",
            "A battery that has gone fully flat a few times may not recover, even after the software is fixed.",
        ),
        source = "https://static.nhtsa.gov/odi/tsbs/2023/MC-10239603-9999.pdf",
        runsTheEngine = false,
    ),
)
