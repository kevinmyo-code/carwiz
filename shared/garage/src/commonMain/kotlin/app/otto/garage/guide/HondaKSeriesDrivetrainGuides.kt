package app.otto.garage.guide

import app.otto.garage.playbook.acuraCar
import app.otto.garage.playbook.civicCar
import app.otto.garage.playbook.hondaCar

private const val JACK_STANDS = "Never get under the car on a jack alone. Use jack stands."

internal val HONDA_K_SERIES_DRIVETRAIN_GUIDES = listOf(
    RepairGuide(
        id = "honda-k20-manual-gearbox-fluid",
        title = "Manual gearbox fluid",
        cars = K20_CIVICS + civicCar(2002..2005, 2.0) + acuraCar("RSX", 2002..2006),
        signs = "The manual gearbox feels stiff or notchy, or its fluid has never been changed. The wrong fluid can cause this too. Do this before you " +
            "blame the gearbox. It does not apply to an automatic.",
        difficulty = Difficulty.Moderate,
        time = "About 1 hour",
        tools = listOf(
            "Floor jack and four jack stands, or a lift",
            "3/8 inch square drive ratchet for the drain plug, and a socket for the filler plug",
            "Torque wrench",
            "Drain pan",
            "Fluid pump, or a funnel with a long hose",
        ),
        parts = listOf(
            "2 quarts of Honda Manual Transmission Fluid. A change takes 1.5 liters, or 1.6 quarts.",
            "New sealing washers for the filler plug and the drain plug",
        ),
        steps = listOf(
            "Drive the car for a few minutes so the fluid flows, then let the exhaust cool.",
            "Raise the whole car and set it level on four jack stands. A tilted car gives a wrong level.",
            "Find the two plugs close together on the gearbox. The filler plug has a hex head, and the drain plug has a square hole in it. Do not open the engine oil drain by mistake.",
            "Open the filler plug first. If it will not turn, stop here, because you could not refill the gearbox.",
            "Check the level with a clean finger. The fluid should reach the edge of the filler hole.",
            "Put the pan under the gearbox, open the drain plug, and let it drain fully.",
            "Look at the old fluid. A little fine gray paste on the plug is normal wear. Chips or slivers of metal mean the gearbox needs a shop.",
            "Clean the drain plug, fit a new washer, and tighten it to 39 newton meters, or 29 foot pounds.",
            "Pump in Honda Manual Transmission Fluid until it just runs out of the filler hole.",
            "Fit the filler plug with a new washer, and tighten it to 44 newton meters, or 33 foot pounds.",
            "Lower the car, drive it through all the gears, and check both plugs for drips.",
        ),
        cautions = listOf(
            JACK_STANDS,
            "Do not use thick gear oil. A Japanese shop that specializes in the Type R sedan says that oil that is too thick can damage its gearbox.",
            "Honda allows 10W-30 or 10W-40 engine oil only for a short time, because it makes the shifting stiffer.",
            "The torques and the amount come from the American Civic Si and RSX manuals. On a Type R, fill to the edge of the hole and check the torques in its own manual.",
        ),
        source = "https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Manual%20Transmission%2FTransaxle/Fluid%20-%20M%2FT/Service%20and%20Repair/",
    ),
    RepairGuide(
        id = "honda-six-speed-third-gear-grind",
        title = "Third gear grinds or pops out",
        cars = listOf(civicCar(2006..2008, 2.0), acuraCar("RSX", 2002..2006)),
        signs = "The six-speed grinds as you shift into third, pops out of third, or resists third. It can come and go, and it is often worse in the " +
            "cold. Honda and Acura traced it to a faulty third gear synchronizer or shift sleeve. No trouble code sets.",
        difficulty = Difficulty.Easy,
        time = "30 minutes for the check. A shop does the repair.",
        tools = listOf("Flashlight"),
        parts = listOf("Honda third gear set, for the shop. It comes with other parts that must be replaced too."),
        steps = listOf(
            "Note when it happens: cold or warm, slow or fast shifts, and only in third or in every gear.",
            "Check that the floor mat does not stop the clutch pedal, and that the clutch fluid is between its marks.",
            "If every gear grinds, or reverse grinds too, check the clutch and bleed its fluid first. One bad gear points inside the gearbox.",
            "Change the gearbox fluid if you do not know its age. Use Honda Manual Transmission Fluid.",
            "Drive the car on a quiet road, and shift from second to third gently, then at a normal pace. Some notchiness into third is normal, Honda says.",
            "If you can, drive another car of the same model in the same way, and compare. That is Honda's own test.",
            "If third still grinds or pops out, take it to a gearbox shop. Tell them about Honda bulletin 08-020 for the Civic Si, or Acura 08-018 for the RSX.",
            "Until it is fixed, shift into third slowly, or go from second to fourth at a higher speed.",
            "The repair takes the gearbox out, replaces the third gear set, and ends with a wheel alignment. If the clutch is worn, have it replaced at the same time.",
        ),
        cautions = listOf(
            "A gear that pops out takes away engine braking. Keep your foot near the brake on a downhill.",
            "Do not force the lever. That wears the synchronizer faster.",
            "The Civic bulletin covers all 2006 and 2007 Civic Sis and the early 2008s. The RSX bulletin covers only the six-speed car.",
        ),
        source = "https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/M%2FT%20-%20Grinds%2FHard%20To%20Shift%20Into%2FPops%20Out%20Of%203rd%20gear/",
    ),
    RepairGuide(
        id = "honda-k20-clutch-bleed",
        title = "Clutch fluid change and bleed",
        cars = K20_CIVICS,
        signs = "The clutch pedal feels soft or uneven, the clutch lets go close to the floor, or the gears are hard to select with the engine running. " +
            "On an older car the fluid is often dark and has never been changed.",
        difficulty = Difficulty.Moderate,
        time = "About 1 hour, with a helper",
        tools = listOf(
            "Box wrench that fits the bleeder screw",
            "Clear tube that fits over the bleeder, and a bottle",
            "Turkey baster or syringe",
            "Floor jack and jack stands, if you cannot reach the bleeder from above",
            "Rags and water",
        ),
        parts = listOf("Honda DOT 3 brake fluid from an unopened bottle"),
        steps = listOf(
            "Look at the clutch fluid reservoir by the firewall. If the level is low, look for a leak at the pedal and at the slave cylinder on the gearbox before you go on.",
            "Cover the paint near the reservoir. Clean the cap, open it, suck out the old fluid, and fill it to the MAX line with new fluid.",
            "Find the bleeder screw on the slave cylinder. Clean it, push the clear tube onto it, and put the other end in the bottle.",
            "Have the helper press the clutch pedal slowly to the floor and hold it, while you open the bleeder.",
            "Close the bleeder before the helper lets the pedal up. If you do not, it sucks air back in.",
            "Repeat until the fluid is clean and no bubbles come through the tube. Refill the reservoir before it falls to the MIN line.",
            "If bubbles keep coming, a block of wood that limits how far the clutch fork moves can help the last air out.",
            "Tighten the bleeder gently, to 8 newton meters, or 6 foot pounds. Then fill the reservoir to MAX.",
            "Press the pedal several times. It should feel firm and even. Check the bleeder for leaks.",
            "Start the engine with the brake on, and check that every gear goes in cleanly.",
            "If the pedal is still soft, or it sinks while you hold it down, the slave or master cylinder is the next suspect.",
        ),
        cautions = listOf(
            "Brake fluid strips paint and harms plastic. Wash a spill off with water at once.",
            "Do not reuse the fluid that you drained, and do not mix brands.",
            JACK_STANDS,
            K20_SOURCE_LIMIT,
        ),
        source = "https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Clutch/Clutch%20Hydraulic%20System/Service%20and%20Repair/",
    ),
    RepairGuide(
        id = "crv-rear-differential-fluid",
        title = "Rear differential groan and fluid",
        cars = listOf(hondaCar("CR-V", 2002..2007)),
        signs = "A four-wheel drive CR-V moans or groans from the back in slow, tight turns, such as in a parking lot. Honda traced it to dirty fluid " +
            "in the rear differential. No trouble code sets.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf(
            "Floor jack and four jack stands, or a lift",
            "3/8 inch square drive ratchet and a torque wrench",
            "Drain pan",
            "Fluid pump or a bottle with a long hose",
            "Brush and solvent",
        ),
        parts = listOf(
            "Honda Dual Pump Fluid II, 08200-9007: 1.1 quarts for 2002 to 2004, or 1.3 quarts for 2005 to 2007. Buy double, because Honda's repair changes it twice.",
            "New sealing washers for the filler plug and the drain plug",
        ),
        steps = listOf(
            "Drive slow, tight circles in an empty lot, and listen. A groan from the back that comes only in turns fits this fault.",
            "Raise the whole car, and set it level on four jack stands.",
            "Brush the dirt off around the filler plug on the rear differential, so none falls in.",
            "Open the filler plug first. If it will not turn, stop here, because you could not refill it.",
            "Put the pan under it, open the drain plug, and let the old fluid drain.",
            "Clean the drain plug, fit a new washer, and tighten it to 47 newton meters, or 35 foot pounds.",
            "Pump in the new fluid until it just runs out of the filler hole. Do not overfill, because the fluid can foam.",
            "Fit the filler plug with a new washer, and tighten it to 47 newton meters.",
            "Lower the car, and drive 2 miles with at least 20 turns.",
            "If it still groans, take it to a shop with a lift for the rest of Honda's repair. The shop runs all four wheels off the ground to clean up the differential's clutches, then changes the fluid again. Ask for Honda bulletin 07-024.",
        ),
        cautions = listOf(
            JACK_STANDS,
            "Do not run the car in gear on jack stands. It can drive off them. That step needs a lift.",
            "Use only Honda Dual Pump Fluid II. Do not use automatic transmission fluid, and do not top up old fluid with the new kind.",
            "A front-wheel drive CR-V has no rear differential, so its noise comes from something else. Honda's bulletin covers every four-wheel drive CR-V from 2002 to 2006, but only early 2007 ones.",
        ),
        source = "https://charm.li/Honda/2004/CR-V%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Drivetrain%20-%20Rear%20Differential%20Moaning%2FGroaning%20On%20Turns/",
    ),
)
