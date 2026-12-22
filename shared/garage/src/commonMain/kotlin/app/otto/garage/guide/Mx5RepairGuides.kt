package app.otto.garage.guide

import app.otto.garage.playbook.miata

internal val MX5_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "mx5-nc-throttle-body-cleaning",
        title = "Clean the throttle body",
        cars = listOf(miata(2006..2009)),
        signs = "The idle dips or hunts, or the engine now and then stalls just as you come to a stop, with no code stored. Mazda traced it to " +
            "carbon in the throttle body that cuts the air at idle.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("Metric sockets", "Torque wrench that reads low values", "Soft lint-free cloths", "Throttle body cleaner", "Flashlight"),
        parts = listOf("Throttle body gasket"),
        steps = listOf(
            "Let the engine cool. Write down the radio presets, then disconnect the battery, negative cable first.",
            "Remove the intake parts between the air filter and the throttle body. Unplug the air flow sensor and any hose on the way, and take a photo.",
            "Unplug the throttle body. Remove its bolts and lift it off the intake with the two coolant hoses still attached.",
            "Stuff a clean cloth in the intake opening so nothing falls in.",
            "Spray cleaner on a cloth, never into the throttle body, and wipe the bore on the air filter side.",
            "Turn it over and wipe the engine side. Then hold the flap open by hand and wipe its edge and the bore behind it. Leave the area around the flap's shaft alone.",
            "Check that no lint or dirt is left. Take the cloth out of the intake and fit a new gasket.",
            "Bolt the throttle body on. Tighten the four bolts in a cross pattern to 71 to 100 inch pounds, which is 8 to 11.5 newton meters.",
            "Refit the intake parts, every hose, and every plug, then connect the battery.",
            "Turn the key to ON without starting the engine, wait one minute, and turn it off. Wait one more minute. The car learns the position of the clean throttle this way.",
            "Start the engine with the lights and the air conditioning off, in neutral or park. Let it idle until the radiator fan comes on, then five minutes more.",
            "If your car has stability control, turn the key to ON. Turn the steering wheel all the way right, then all the way left, until the DSC OFF light goes out. Switch off, then ON again. The DSC light must go out. If it stays on, take the negative battery cable off and do this step again.",
            "Set the clock and the radio again. If the windows no longer go up or down with one touch, reset them as the owner's manual says.",
        ),
        cautions = listOf(
            "The throttle flap snaps shut on a spring. Keep your fingers clear of its edge.",
            "Work on a cold engine, because the throttle body has hot coolant running through it. Do not pull its coolant hoses off.",
            "Taking the battery cable off makes the car forget where straight ahead is, and stability control does not work until you reset it.",
            "Throttle cleaner burns. Keep it away from sparks and hot parts.",
            "If the check engine light is on, read the code first. This guide is for a poor idle with no code.",
        ),
        source = "https://charm.li/Mazda/2006/MX-5%20Miata%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20-%20Unstable%20Idle%2FEngine%20Stalling/",
    ),
    RepairGuide(
        id = "mx5-nd-hood-seal-power-loss",
        title = "Check the hood seal when power is down",
        cars = listOf(miata(2016..2020)),
        signs = "The car feels flat when you ask for full power, with no warning light and no code. Mazda found that the rubber seal under the " +
            "hood can come loose and block the engine's air intake.",
        difficulty = Difficulty.Easy,
        time = "10 minutes",
        tools = listOf("Flashlight"),
        parts = listOf("Hood weatherstrip for your year, only if yours is torn"),
        steps = listOf(
            "Switch the engine off, let it cool, and open the hood.",
            "Follow the rubber seal along the underside of the hood. Look for a part that hangs down or has lost its clips.",
            "Look at the mouth of the air intake. Check that the seal, leaves, or a plastic bag do not cover it.",
            "Press the loose seal back into place along its full length. Give it a light tug to check that it holds.",
            "If it is torn or a clip is broken, replace the seal. Do not glue it.",
            "Close the hood, and open it once more to check that the seal stayed in place.",
            "Try full power on a safe, open road. If the car is still flat, scan it for codes and check the air filter.",
        ),
        cautions = listOf(
            "Keep your hands clear of the radiator fan. It can start by itself when the engine is hot.",
            "If the engine stalls, stumbles, or will not restart, do not keep driving to test it. Ask a Mazda dealer to check the VIN for the fuel pump recall 21V-875 and the longer fuel pump warranty.",
        ),
        source = "https://static.nhtsa.gov/odi/tsbs/2023/MC-10238695-0001.pdf",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "mx5-nd-rf-roof-drains",
        title = "Test and clean the roof drains on the RF hardtop",
        cars = listOf(miata(2016..2022)),
        signs = "Water inside after rain on an MX-5 RF, the one with the folding hardtop. Its two drains at the bottom of the rear window clog " +
            "with leaves and dust. This does not apply to the soft top car.",
        difficulty = Difficulty.Easy,
        time = "20 minutes",
        tools = listOf("Measuring cup", "Water, or washer fluid in freezing weather", "Vacuum with a narrow nozzle", "Watch or phone timer"),
        parts = emptyList(),
        steps = listOf(
            "Park on level ground. Find the two drain openings, one on each side, at the lower edge of the rear window.",
            "Pick and vacuum the leaves and dirt out of both openings.",
            "Pour 300 milliliters, about a cup and a quarter, into one opening. Within ten seconds, pour in the same amount again.",
            "Start the timer and watch the water come out under the car. In a clear drain, the flow drops to single drips after about 25 to 30 seconds.",
            "If it still runs after 30 seconds, or only drips from the start, that drain is partly blocked.",
            "Test the other side the same way.",
            "If one is blocked, vacuum it again and repeat the test. If it is still slow, stop there and book a drain cleaning at a dealer.",
            "From now on, clear the openings and pour about 200 milliliters through each at least every six months. Do it every one to three months if you park near trees or dust.",
        ),
        cautions = listOf(
            "In freezing weather, use washer fluid. Plain water can freeze in the drain and block it.",
            "Do not push a wire or blow air down the drain. There are valves inside, and the deep cleaning needs a tube cut to a set depth with the trim off.",
            "If the car is still under its new car warranty, ask the dealer about bulletin 09-035/22 before you pay. It allows one free cleaning.",
        ),
        source = "https://static.nhtsa.gov/odi/tsbs/2022/MC-10222574-0001.pdf",
        runsTheEngine = false,
    ),
)
