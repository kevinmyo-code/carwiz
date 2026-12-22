package app.otto.garage.guide

import app.otto.garage.playbook.evoX
import app.otto.garage.playbook.ralliart

internal const val EVO_X_2012_PAGES =
    "https://charm.li/Mitsubishi/2012/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis"

internal val EVO_X_CHECK_GUIDES = listOf(
    RepairGuide(
        id = "evo-x-boost-check",
        title = "Boost leak and wastegate check",
        cars = listOf(evoX(2008..2015)) + ralliart(2009..2015),
        signs = "Weak pull, or a sudden cut in power, when the turbo should be pushing. Codes P0234, P2263, P0243, or P0247.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("Screwdriver and sockets for the clamps", "Flashlight", "Multimeter", "Hand pump that makes both pressure and vacuum"),
        parts = listOf("Hose, clamp, or solenoid, only if the check finds a bad one"),
        steps = listOf(
            "Let the engine cool completely, and turn the ignition off.",
            "Follow the intake pipes from the turbo to the intercooler, and from there to the throttle. Look for a split hose or a loose clamp at each joint.",
            "Find the small rubber hoses between the wastegate actuator on the turbo and its solenoid. One that is off or cracked lets boost go too high.",
            "Unplug the wastegate solenoid. The Evo X has two. Number 1 has a brown connector, and number 2 has a black one. The Ralliart has one.",
            "Measure across the two pins of each solenoid. A good one reads 29 to 35 ohms at about 68 degrees Fahrenheit. Plug it back in.",
            "Connect the pump to the wastegate actuator and add pressure slowly. The rod should start to move at 14.3 to 14.7 psi " +
                "on an Evo X, and at 11.4 to 11.8 psi on a Ralliart.",
            "Take off the turbo bypass valve. Pull about 15 inches of vacuum on its small nipple. It should hold the vacuum, and the valve should move.",
            "Fix what failed, refit everything, and clear the codes.",
            "Start the engine, listen for a hiss, then drive gently and see whether the code returns.",
            "If everything passed, have a shop measure the boost the way the manual does, with the wastegate solenoid bypassed. At full throttle in second " +
                "gear above 3,000 rpm, the range is then 12.4 to 23.0 psi on the Evo X, and 9.9 to 17.6 psi on the Ralliart.",
        ),
        cautions = listOf(
            "The turbo and its pipes stay hot long after a drive.",
            "Never put 17 psi or more into an Evo X actuator, or 13.6 psi or more into a Ralliart one. That damages its diaphragm.",
            "With P0234, stay out of boost until it is fixed.",
            "Do not test boost at full throttle on a public road.",
        ),
        source = "$EVO_X_2012_PAGES/Powertrain%20Management/Fuel%20Delivery%20and%20Air%20Induction/Turbocharger/Testing%20and%20Inspection/Intake%20Charge%20Pressure%20Check/",
    ),
    RepairGuide(
        id = "evo-x-fuel-smell-check",
        title = "Fuel smell and fuel leak recalls",
        cars = listOf(evoX(2008..2009), evoX(2014..2015)) + ralliart(2009..2009) + ralliart(2014..2015),
        signs = "A smell of gas, or a wet spot under the car. Mitsubishi recalled these cars for two different fuel leaks.",
        difficulty = Difficulty.Easy,
        time = "15 minutes",
        tools = listOf("Flashlight"),
        parts = emptyList(),
        steps = listOf(
            "Do not start the engine. Leave the car outside, away from flames and sparks, and let it cool.",
            "Look up your VIN on the NHTSA recall page, or call a Mitsubishi dealer. The recall repairs are free.",
            "On a 2008 or 2009, ask about recall 09V-349. The fuel return pipe on the engine can crack from vibration.",
            "On those cars, open the hood and look along the metal fuel return pipe where it is fixed to the engine. Look for a crack or a wet spot.",
            "On a 2014 or 2015 built up to early September 2014, ask about recall 15V-546. The right parking brake cable can rub the fuel tank until it rusts.",
            "On those cars, crouch beside the right rear wheel and shine a light at the tank where the cable passes. Look for rubbed paint, rust, or a wet spot.",
            "If you find fuel, do not drive. Have the car towed to the dealer.",
            "If you find nothing but the smell stays, have a shop check the fuel system before you drive far.",
        ),
        cautions = listOf(
            "Leaking gas can catch fire. Do not smoke, and use no open flame or hot work light.",
            "Do not loosen a fuel pipe. The fuel in it can be under pressure.",
            "Never crawl under the car on its jack.",
        ),
        source = "https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=09V349000",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "evo-x-drive-belt",
        title = "Drive belt",
        cars = listOf(evoX(2008..2015)),
        signs = "A battery light, a squeal, or heavy steering. On 2008 to 2011 cars the belt can come off, and then the battery drains and the engine stalls.",
        difficulty = Difficulty.Moderate,
        time = "1 hour",
        tools = listOf("Box wrench or belt tool that fits the tensioner", "L-shaped hex wrench to lock the tensioner", "Flashlight", "Chalk", "Phone for a photo"),
        parts = listOf("Rubber drive belt, the current Mitsubishi part for your VIN"),
        steps = listOf(
            "On a 2008 to 2011, check the VIN for recall 14V-562 first. A dealer fits a rubber belt, and any worn pulleys, for free.",
            "Turn the ignition off and let the engine cool.",
            "Move the small coolant tank beside the radiator out of the way.",
            "Take a photo of the belt's path. If the old belt goes back on, chalk an arrow on it for the direction it turns.",
            "Look at the pulleys. Worn grooves will ruin a new belt.",
            "From above, put the wrench on the tensioner's pulley bolt and turn it counterclockwise until the belt goes slack.",
            "Slide the hex wrench into the hole in the tensioner to lock it, then take the belt off.",
            "Fit the new belt along the same path, with every rib in its groove.",
            "Hold the tensioner with the wrench, pull the hex wrench out, and let the tensioner take up the slack slowly.",
            "Turn the crankshaft clockwise one full turn by hand. Check that the mark on the tensioner is inside its range.",
            "Refit the coolant tank, start the engine, and watch the belt run for a minute.",
        ),
        cautions = listOf(
            "The tensioner is strong. Seat the wrench fully, and keep your fingers clear of the belt.",
            "Keep hands, hair, and sleeves away from the belt when the engine runs.",
            "If the belt comes off while you drive, stop somewhere safe. The battery will run down and the engine will stall.",
        ),
        source = "$EVO_X_2012_PAGES/Engine%2C%20Cooling%20and%20Exhaust/Engine/Drive%20Belts%2C%20Mounts%2C%20Brackets%20and%20Accessories/Drive%20Belt/Service%20and%20Repair/",
    ),
)
