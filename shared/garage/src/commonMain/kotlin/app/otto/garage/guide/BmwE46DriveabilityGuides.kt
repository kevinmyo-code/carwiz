package app.otto.garage.guide

import app.otto.garage.playbook.E46_M54
import app.otto.garage.playbook.E46_SIXES

internal val BMW_E46_DRIVEABILITY_GUIDES = listOf(
    RepairGuide(
        id = "e46-crankshaft-sensor",
        title = "Crankshaft position sensor",
        cars = E46_SIXES,
        signs = "On E46 sixes, a failing crankshaft sensor makes the engine crank without starting, crank for a long time before " +
            "it starts, or stall, often with code P0335 or P0339.",
        difficulty = Difficulty.Moderate,
        time = "1 to 4 hours, because the sensor is hard to see and reach",
        tools = listOf(
            "Jack and jack stands, or ramps",
            "Short 5 millimeter hex bit, a small ratchet, and a short extension",
            "Socket set for the underbody panel and the reinforcement plate",
            "Pick tool for the old O-ring",
            "Torque wrench",
        ),
        parts = listOf(
            "Crankshaft position sensor with a new O-ring",
            "Eight new large bolts for the reinforcement plate, if your car has one",
        ),
        steps = listOf(
            "Read the codes and write them down. Then let the engine cool, switch the ignition off, take the key out, and disconnect " +
                "the negative battery cable, because the starter is right next to where you work.",
            "Set the front of the car on jack stands or ramps. Remove the front underbody panel, then the reinforcement plate, if " +
                "there is one. Keep any washers you find above its rear bolts.",
            "Find the sensor on the left side of the engine block, below the starter. If a small vacuum tank for the exhaust flap is " +
                "in the way, take it off.",
            "Press the tab and unplug the sensor. Look for a loose pin, oil in the plug, or a chafed wire before you blame the sensor.",
            "Clean the head of the sensor's one bolt, push the 5 millimeter hex bit all the way in, and remove the bolt. If yours " +
                "takes a Torx bit instead, use that.",
            "Pull the sensor straight out. If its O-ring stayed in the hole, pick it out.",
            "Wipe the hole clean. Fit the new sensor with its new O-ring, and push it flush by hand before you start the bolt. " +
                "Tighten the bolt to the factory torque. It is a small bolt, so snug is enough.",
            "Plug the sensor in, and refit the vacuum tank if you took it off.",
            "Bolt the reinforcement plate back on, with the washers if you found any. Fit new large bolts, the rear ones first, " +
                "tighten them to 59 newton meters, and turn each one 90 degrees more. Then refit the underbody panel.",
            "Lower the car, reconnect the battery, and clear the codes. Start the engine, drive until it is fully warm, and check " +
                "that the code stays away.",
        ),
        cautions = listOf(
            "Never work under the car on a jack alone. Use jack stands or ramps.",
            "Never drive without the reinforcement plate. BMW says that it can damage the front axle.",
            "On an all-wheel drive car, the front driveshaft may block the way from below. Owners have also reached this sensor from the " +
                "top, with the intake boots and the DISA valve off.",
            "If the bolt strips or snaps, stop and use an extractor, or go to a shop. Do not hammer near the engine case.",
            "On a 2001 car built up to January 2001, BMW also found a software mistake that sets this code, so a new sensor alone may not cure it.",
        ),
        source = "https://workshop-manuals.com/bmw/3_series_e46/330i_m54_sal/2_repair_instructions/12__engine_electrical_system_(m54)/" +
            "14__electronic_switching_or_contr.units/1_ra__replacing_pulse_generator_on_crankshaft_(m54_m56)/",
    ),
    RepairGuide(
        id = "e46-intake-boots",
        title = "Intake boots between the airflow sensor and the throttle",
        cars = E46_M54,
        signs = "On the M54 engine, the two rubber intake boots crack with age and let in air, so the idle is rough, the engine starts " +
            "hard, or lean codes such as P0171 and P0174 set. The cracks often hide on the underside.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf(
            "10 millimeter socket",
            "6 millimeter nut driver or a long flathead screwdriver for the clamps",
            "T40 Torx bit",
            "Torque wrench",
            "Work light",
        ),
        parts = listOf(
            "Both intake boots",
            "New hose clamps",
            "A new DISA valve O-ring, if the old one is flat or hard",
        ),
        steps = listOf(
            "With the ignition off and the engine cool, unplug the airflow sensor and loosen the clamp between the sensor and the first boot.",
            "Unclip any wiring from the air filter box, remove its 10 millimeter fasteners, and lift the box out with the airflow " +
                "sensor still on it.",
            "Pull the vacuum hose connector out of the boot. Take a photo first, so that every hose goes back where it was.",
            "Unplug the DISA valve on the side of the intake manifold, remove its two T40 bolts, and slide it out. It gives you room for the lower boot. " +
                "If a small suction jet pump is screwed to the manifold there, take that off too.",
            "Loosen the two clamps at the far end of the lower boot. One is on the throttle, and one is on the idle control valve. " +
                "Reach them from below with the nut driver, near the engine mount.",
            "Pull both boots out together. Bend them open and look for cracks, most of all in the folds and on the underside.",
            "Mark how the two boots line up, loosen the clamps between them, and pull them apart. Put the new pair together the same way.",
            "Push the lower boot fully onto the throttle and the idle control valve. Then tighten both clamps, and feel all the way " +
                "round for an edge that folded under.",
            "Refit the suction jet pump if you took one off. Refit the DISA valve, tighten its two bolts to 10 newton meters, and plug it in.",
            "Put a little acid-free grease on the seals of the airflow sensor and the filter box. Slide the box back onto its rubber " +
                "mounts, push the sensor into the first boot, and tighten the clamp.",
            "Reconnect the vacuum hose and the airflow sensor. Start the engine and listen for a hiss. Clear the codes, and check the " +
                "fuel trims after a drive.",
        ),
        cautions = listOf(
            "Do not drop a clamp or a screw into the open throttle. Cover it with a clean rag while the boots are off, and take the rag out again.",
            "Replace both boots together. They are the same age, and the job is the same.",
            "Do not overtighten the clamps. They cut into the rubber.",
            "If the DISA valve rattles or its flap is loose, replace it before you put it back.",
        ),
        source = "https://workshop-manuals.com/bmw/3_series_e46/330i_m54_sal/2_repair_instructions/13__fuel_system_(m54)/" +
            "54__throttle_and_operation/3_ra__replacing_intake_hose_(between_connecting_piece_and_throttle_assembly)_(m54)/",
    ),
)
