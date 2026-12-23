package app.otto.garage.guide

import app.otto.garage.playbook.evoX
import app.otto.garage.playbook.ralliart

private const val EVO_X_2008_MANUAL =
    "https://roadraceengineering.com/evo/tech/manual/Manual%20-%20EVO%20X/EVO%20X%20Repair%20Manual"

internal const val EVO_X_2008_PAGES =
    "https://charm.li/Mitsubishi/2008/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis"

internal val EVO_X_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "evo-x-spark-plugs",
        title = "Spark plugs and coils",
        cars = listOf(evoX(2008..2015)),
        signs = "Worn or cracked plugs make the Evo X misfire, hesitate under boost, or knock. The gap grows as they wear.",
        difficulty = Difficulty.Easy,
        time = "About 1 hour",
        tools = listOf("Ratchet and extension", "Small socket for the coil bolts", "Spark plug socket", "Torque wrench", "Wire gap gauge"),
        parts = listOf("4 iridium spark plugs of the factory type"),
        steps = listOf(
            "Let the engine cool completely, and turn the ignition off.",
            "Remove the engine cover.",
            "Unplug the connector on the first coil. Press its clip and pull on the connector, not on the wires.",
            "Remove the coil bolt and pull the coil straight up.",
            "Blow any dirt out of the well, then unscrew the plug with the spark plug socket.",
            "Look at the old plug. Broken or slipped white porcelain means it was failing. Oil on it means the valve cover seal leaks.",
            "Check the new plug's gap with a wire gauge. The factory gap is 0.5 to 0.6 millimeters, or 0.020 to 0.023 inches.",
            "Start the plug by hand until it threads in freely, then torque it to 13 foot-pounds.",
            "Push the coil on, tighten its bolt to 84 inch-pounds, and plug it in until it clicks.",
            "Do the other three cylinders one at a time, then fit the cover and start the engine.",
        ),
        cautions = listOf(
            "Do not bend an iridium plug to change its gap. Exchange it if the gap is wrong.",
            "Do not overtighten. That cracks the porcelain.",
            "Never work on a hot engine. The threads in the head can strip.",
        ),
        source = "https://roadraceengineering.com/evo/tech/manual/Manual%202010%20EVO%20X/10_GS41EVO_MMNA_SM/GR00003300-16.pdf",
    ),
    RepairGuide(
        id = "evo-x-fuel-pump-relay",
        title = "Fuel pump relay",
        cars = listOf(evoX(2008..2015)) + ralliart(2009..2015),
        signs = "The black factory relay wears out. The engine then runs lean and sputters under boost.",
        difficulty = Difficulty.Easy,
        time = "10 minutes",
        tools = listOf("None, or small pliers"),
        parts = listOf("Blue fuel pump relay, Mitsubishi part 8627A024"),
        steps = listOf(
            "Turn the ignition off and open the hood.",
            "Open the fuse box under the hood, and find the fuel pump relay on the map in its lid.",
            "Look at its color. A black relay is the weak one. A blue or green one has already been upgraded.",
            "Pull the relay straight up. Rock it gently if it is tight.",
            "Look at the socket for burnt or loose terminals.",
            "Push the blue relay in until it is fully down.",
            "Start the engine and let it idle for a minute.",
            "If you have a wideband gauge, check that the mixture is rich again under boost before you drive hard.",
        ),
        cautions = listOf(
            "A lean engine under boost can be destroyed. Stay out of boost until the relay is changed.",
            "Shaking the relay does not prove it is good.",
        ),
        source = "https://roadraceengineering.com/blog/2012/10/11/black-relays-evo-xralliart/",
    ),
    RepairGuide(
        id = "evo-x-timing-chain-check",
        title = "Timing chain stretch check",
        cars = listOf(evoX(2008..2015)) + ralliart(2009..2015),
        signs = "P0012, a message that the engine system needs service, chain noise, or a new lopey idle.",
        difficulty = Difficulty.Hard,
        time = "2 to 3 hours",
        tools = listOf("Socket set", "Large socket and bar for the crankshaft pulley", "Low-range torque wrench", "Flashlight", "Gasket scraper"),
        parts = listOf("Liquid gasket, Three Bond 1217G or equal", "Valve cover gasket if yours is hard"),
        steps = listOf(
            "Let the engine cool, turn the ignition off, and take off the engine cover.",
            "Remove all four ignition coils.",
            "Remove the valve cover, then the upper chain guide if your car has one. Mitsubishi left it out of many cars built from October 2009.",
            "Turn the crankshaft clockwise only, until the marks on the cam sprockets line up with the top face of the cylinder head.",
            "Look down into the chain case with one eye. Move until the front and rear edges of the stretch indicator line up as one line.",
            "See where the end of the chain's top link sits. Left of the indicator, the chain is within its limit.",
            "Right of the indicator, the chain has stretched too far. Stop here and plan a new timing chain and oil pump chain.",
            "If the chain is good, refit the upper guide if there was one, and clean off all the old sealant.",
            "Put on a 4 millimeter bead of sealant where it was, and fit the cover within 3 minutes.",
            "Tighten the cover bolts in order to 3 newton meters, then again to 5.5 newton meters, about 49 inch-pounds.",
            "Refit the coils, and have a shop with the factory scan tool reset the chain's learned value.",
        ),
        cautions = listOf(
            "If the chain is stretched and the idle is rough, do not run the engine. A jumped chain bends valves.",
            "Never turn the crankshaft counterclockwise.",
            "Do not drop anything into the chain case.",
            "On a 2010 car that had P0016 or P0017, Mitsubishi clears the chain's learned value after the repair and checks the chain again. " +
                "That takes the factory scan tool.",
        ),
        source = "https://roadraceengineering.com/blog/2012/10/15/4b11-timing-chain-good-bad-and-ugly-mostly-ugly-not-so-much-good",
    ),
    RepairGuide(
        id = "evo-x-sst-fluid",
        title = "Twin-clutch SST fluid",
        cars = listOf(evoX(2008..2015)),
        signs = "For cars with the twin-clutch SST only. Old or wrong fluid gives harsh or late shifts, overheating, and pressure codes.",
        difficulty = Difficulty.Moderate,
        time = "2 to 3 hours",
        tools = listOf("A lift that holds the car level", "Socket set", "Torque wrench", "Drain pan that holds 6 quarts", "Long funnel or fluid pump"),
        parts = listOf("6 quarts of Mitsubishi Dia-Queen SSTF-I"),
        steps = listOf(
            "On level ground, let the engine idle for 15 minutes to warm the fluid.",
            "With your foot on the brake, hold the lever in each position for 20 seconds, manual mode too. Go back to park and stop the engine.",
            "Raise the car level on the lift, then remove the under cover below the engine.",
            "Remove the air filter and the intake duct, then open the fill plug on top of the transmission. Do this before you drain anything.",
            "Remove both drain plugs and let the fluid drain for 3 minutes. Cars built up to early November 2008 have a third plug close to one of them. Leave that one in.",
            "Measure what came out. Expect about 5.5 liters, or 5.8 quarts. The rest stays in the cooler, the filter, and the transmission.",
            "Refit both drain plugs and torque them to 26 foot-pounds.",
            "Pour about 5.5 liters, or 5.8 quarts, of new SSTF-I into the fill hole, even if less came out.",
            "Refit the fill plug and torque it to 26 foot-pounds. Refit the intake duct, the air filter, and the under cover.",
            "Lower the car, start the engine, and look for leaks.",
        ),
        cautions = listOf(
            "Use only SSTF-I. Other fluids damage the clutches and solenoids.",
            "The transmission has no dipstick, so the car has to sit level. Most jack stands must not hold both ends of a car at once, so use a lift.",
            "Never start the engine or move the lever while the car is raised.",
            "The fluid and exhaust are hot enough to burn you.",
            "These steps leave the old filter in. It is a cartridge in a screw-on case behind the left side cover of the engine bay. When " +
                "the filter is changed and the cooler is drained too, the refill is about 6.2 liters, or 6.6 quarts.",
        ),
        source = "$EVO_X_2008_PAGES/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/TC-SST%20Transmission%20-%20Corrected%20Drain%20Plug%20Locations/",
    ),
    RepairGuide(
        id = "evo-x-awc-fluid-check",
        title = "All-wheel control fluid check",
        cars = listOf(evoX(2008..2015)),
        signs = "An all-wheel control service message, code C161E, or a noisy pump at the back of the car.",
        difficulty = Difficulty.Easy,
        time = "15 minutes, after the car has sat for 90 minutes",
        tools = listOf("Flat screwdriver for the trim", "Flashlight", "Small funnel"),
        parts = listOf("Mitsubishi Diamond ATF SP III, only if it is low"),
        steps = listOf(
            "Let the car sit for 90 minutes or more at 50 to 86 degrees Fahrenheit, so the stored pressure drops. Wait longer if it is colder.",
            "Open the trunk and remove the side trim lid on the right.",
            "Find the small fluid reservoir behind it.",
            "Check that the fluid is between the MAX and MIN lines.",
            "If it is low, add Diamond ATF SP III slowly until it is between the lines.",
            "Refit the cap and the trim lid.",
            "Look under the rear of the car at the pump unit and its pipes for rust and wet spots.",
            "Drive, then check the level again after another long rest. A falling level means a leak to fix.",
        ),
        cautions = listOf(
            "Do not let the reservoir run empty. Air in the system makes the pump noisy and wears it out.",
            "After a repair, the system must be bled with the factory scan tool running the pump. That is a shop job.",
        ),
        source = "$EVO_X_2008_MANUAL/GR00001900-27.pdf",
        runsTheEngine = false,
    ),
)
