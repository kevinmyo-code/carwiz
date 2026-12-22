package app.otto.garage.guide

import app.otto.garage.playbook.civicCar
import app.otto.garage.playbook.delSol

private const val COLD_VALVES = "Never set the valves on a warm engine. The gaps will be wrong."

private const val RETIGHTEN_THE_CRANK_BOLT = "Turning the engine by the crank bolt can loosen it, so do not skip the final tightening."

private const val CHECK_THE_SWAP =
    "Engine swaps are common on these cars. Go by the engine that is in the car now, not by the badge or the year."

internal val HONDA_CLASSIC_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "honda-d-series-valve-adjustment",
        title = "Valve adjustment on a single cam D16 engine",
        cars = listOf(civicCar(1992..2000, 1.6), delSol(1993..1997, 1.6)),
        signs = "The top of the engine ticks, or it idles rough with good plugs and wires. This guide is only for the single cam 1.6 liter D16. " +
            "The twin cam B16 and B18 engines use different gaps.",
        difficulty = Difficulty.Hard,
        time = "2 to 3 hours",
        tools = listOf(
            "Feeler gauges from 0.18 to 0.27 millimeters",
            "Wrench and screwdriver for the locknuts",
            "Socket set",
            "Torque wrench that reads to 134 foot pounds",
            "Floor jack and jack stands",
        ),
        parts = listOf("Valve cover gasket and spark plug seals", "Liquid gasket"),
        steps = listOf(
            "Read the valve cover first. If it says DOHC, stop, because a twin cam engine needs other gaps.",
            "Let the engine cool until the cylinder head is below 100 degrees Fahrenheit, best after a night parked.",
            "Label the spark plug wires and take them off. Then take off the valve cover and the upper timing belt cover.",
            "Turn the engine by the crank bolt, counterclockwise only, until the UP mark on the cam pulley is at the top and its two small marks line up level with the top of the cylinder head, or with the pointers on the cover. Cylinder 1, by the belts, is now at the top.",
            "Check the cylinder 1 valves. The intake gap is 0.18 to 0.22 millimeters and the exhaust gap is 0.23 to 0.27 millimeters.",
            "If a gap is off, loosen its locknut and turn the screw until the gauge slides with a slight drag.",
            "Hold the screw still and tighten the locknut. On a 1996 to 2000 engine use 20 newton meters with VTEC, but only 18 without VTEC. For older engines, use the factory value. Then check the gap again.",
            "Turn the crank 180 degrees counterclockwise and do cylinder 3. The UP mark now points to the exhaust side.",
            "Turn it another 180 degrees counterclockwise and do cylinder 4.",
            "Turn it another 180 degrees counterclockwise and do cylinder 2. The UP mark now points to the intake side.",
            "Tighten the crank pulley bolt to 134 foot pounds.",
            "Clean the groove in the valve cover and fit the new gasket and plug seals. Put a dab of liquid gasket at the four corners of the cam cutouts, and fit the cover within five minutes.",
            "Tighten the cover nuts in two or three rounds to 9.8 newton meters, about 7 foot pounds. Refit the upper timing belt cover.",
            "Wait 30 minutes. Then refit the plug wires, start the engine, and look for oil leaks.",
        ),
        cautions = listOf(
            COLD_VALVES,
            "On the engine without VTEC the rocker arms are aluminum, and too much force on a locknut damages them.",
            RETIGHTEN_THE_CRANK_BOLT,
            CHECK_THE_SWAP,
            JACK_STANDS_ONLY,
        ),
        source = "https://charm.li/Honda/2000/Civic%20EX%20Coupe%20L4-1590cc%201.6L%20SOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Cylinder%20Head%20Assembly/Valve%20Clearance/Adjustments/",
    ),
    RepairGuide(
        id = "integra-b18b-valve-adjustment",
        title = "Valve adjustment on an Integra LS, RS, or GS twin cam engine without VTEC",
        cars = listOf(integraFour(1992..2001)),
        signs = "The top of the engine ticks, or it idles rough with good plugs and wires. This guide is only for the 1.8 liter B18A and B18B, " +
            "the engine without VTEC. The Integra GS-R and Type R use different gaps.",
        difficulty = Difficulty.Hard,
        time = "2 to 3 hours",
        tools = listOf(
            "Feeler gauges from 0.08 to 0.20 millimeters",
            "Wrench and screwdriver for the locknuts",
            "Socket set",
            "Torque wrench that reads to 130 foot pounds",
            "Floor jack and jack stands",
        ),
        parts = listOf("Valve cover gasket set"),
        steps = listOf(
            "Read the valve cover first. If it says VTEC, stop, because that engine needs other gaps.",
            "Let the engine cool until the cylinder head is below 100 degrees Fahrenheit, best after a night parked.",
            "Label the spark plug wires and take them off. Then take off the valve cover.",
            "Turn the engine by the crank bolt, counterclockwise only, until the UP marks on both cam pulleys point up and the white mark on the crank pulley meets the pointer. Cylinder 1, by the belts, is now at the top.",
            "Check the cylinder 1 valves. The intake gap is 0.08 to 0.12 millimeters and the exhaust gap is 0.16 to 0.20 millimeters.",
            "If a gap is off, loosen its locknut and turn the screw until the gauge slides with a slight drag.",
            "Hold the screw still, tighten the locknut to 25 newton meters, about 18 foot pounds, and check the gap again.",
            "Turn the crank 180 degrees counterclockwise and do cylinder 3. The UP marks now point to the exhaust side.",
            "Turn it another 180 degrees counterclockwise and do cylinder 4. The UP marks now point straight down.",
            "Turn it another 180 degrees counterclockwise and do cylinder 2. The UP marks now point to the intake side.",
            "Tighten the crank pulley bolt to 177 newton meters, about 130 foot pounds.",
            "Fit the valve cover with a new gasket and new plug seals. Use the factory values for the cover nuts and for where liquid gasket goes.",
            "Refit the plug wires, start the engine, and look for oil leaks.",
        ),
        cautions = listOf(COLD_VALVES, RETIGHTEN_THE_CRANK_BOLT, CHECK_THE_SWAP, JACK_STANDS_ONLY),
        source = "https://charm.li/Acura/2000/Integra%20LS%20Coupe%20L4-1834cc%201.8L%20DOHC%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Cylinder%20Head%20Assembly/Valve%20Clearance/Adjustments/",
    ),
    RepairGuide(
        id = "honda-classic-spark-plugs-wires",
        title = "Spark plugs and plug wires on a 1990s Civic, del Sol, or Integra",
        cars = HONDA_1990S_FOURS,
        signs = "The engine misfires, idles rough, or hesitates under load, or the plugs and wires are old. Check the distributor cap and rotor at the " +
            "same time, because worn ones feel the same.",
        difficulty = Difficulty.Easy,
        time = "About 1 hour",
        tools = listOf("Spark plug socket with an extension", "Torque wrench", "Wire feeler gauge", "Multimeter", "Masking tape and a pen"),
        parts = listOf("Four spark plugs for the engine that is in the car", "Plug wires, only if one fails the test"),
        steps = listOf(
            "Find out which engine is in the car, because the plugs differ. Read the valve cover and the emissions label under the hood.",
            "Let the engine cool. Label each plug wire with its cylinder number. Cylinder 1 is the one by the belts.",
            "Pull each wire off by its rubber boot. Do not pull or bend the wire itself.",
            "Look down each plug well. If you find oil, the plug seals under the valve cover usually leak. Soak it up before you take the plug out.",
            "Measure each wire from end to end at room temperature. Replace it if it reads more than 25,000 ohms, or if a terminal is broken.",
            "Blow any dirt out of the wells, then take the plugs out.",
            "Pick the new plugs. The D16 in a 1996 to 2000 Civic DX, LX, or EX and the Integra LS take NGK ZFR5F-11. The Civic Si and del Sol twin cam B16 take NGK PFR6L-13. The Integra GS-R takes NGK PFR6G-13. For any other engine, such as the Integra Type R, use the plug and the gap on its label or in its manual.",
            "Check the gap. The ZFR5F-11 takes 1.0 to 1.1 millimeters. The PFR6L-13 and PFR6G-13 take 1.2 to 1.3 millimeters, and Honda says never to bend those platinum plugs. Replace one that is out of range.",
            "Put a little anti-seize on the threads and screw each plug in by hand until it stops.",
            "Tighten each plug to 18 newton meters, about 13 foot pounds.",
            "Push each wire on until it clicks, start the engine, and listen for an even idle.",
        ),
        cautions = listOf(
            "Start every plug by hand. The cylinder head is aluminum, and a crossed thread ruins it.",
            "The ignition makes a dangerous shock. Never touch a plug wire while the engine runs.",
            CHECK_THE_SWAP,
        ),
        source = "https://charm.li/Honda/2000/Civic%20EX%20Coupe%20L4-1590cc%201.6L%20SOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Spark%20Plug/Testing%20and%20Inspection/",
    ),
    RepairGuide(
        id = "honda-distributor-oil-leak",
        title = "Oil leak at the distributor",
        cars = HONDA_1990S_FOURS,
        signs = "Oil sits under the distributor or runs down that end of the engine. The rubber O-ring that seals the distributor to the cylinder head " +
            "dries out with age. The valve cover, the VTEC solenoid, and the distributor's own shaft seal leak in the same area, so find the spot first.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("Socket set and a torque wrench", "Brake cleaner and rags", "Flashlight", "Paint marker", "Timing light", "A short piece of wire"),
        parts = listOf("Distributor O-ring", "Engine oil"),
        steps = listOf(
            "On a cold engine, clean the distributor, the edge of the valve cover, and the VTEC solenoid if there is one. Drive a day or two, then look for the highest wet spot.",
            "Oil at the valve cover edge means the cover gasket. Oil at the solenoid means its gaskets. Oil around the distributor's base means the O-ring.",
            "Turn the key off, label the plug wires, and take the distributor cap off. Oil inside the cap means the seal inside the distributor leaks, and a new O-ring does not fix that.",
            "Paint a line across the distributor and the cylinder head, so you can put it back at the same angle.",
            "Unplug the distributor, take out its mounting bolts, and pull it straight out.",
            "Take the old O-ring off, wipe the hole clean, coat the new O-ring with engine oil, and fit it.",
            "Slide the distributor in and turn its shaft until the lugs drop into the end of the cam. They are offset, so it fits only one way.",
            "Line up the paint marks, fit the bolts loosely, and refit the plugs, cap, and wires.",
            "Set the timing. Warm the engine up until the radiator fan comes on, then let it idle with everything electrical off. Join the two terminals of the two-pin service connector under the passenger side of the dash.",
            "Clip the timing light to the cylinder 1 wire and point it at the crank pulley. The red mark should meet the pointer. That is 12 degrees on a 1996 or newer single cam Civic or del Sol, and 16 degrees on a B16, an Integra, or a 1992 to 1995 D16.",
            "Turn the distributor counterclockwise to advance the timing, or clockwise to retard it.",
            "Tighten the bolts and check the timing once more. A 1996 or newer single cam Civic or del Sol takes 18 newton meters. A 1992 or 1993 Integra takes 22. The other cars take 24.",
            "Take the wire out of the service connector, and check for oil after a few drives.",
        ),
        cautions = listOf(
            "Keep hands, sleeves, and the timing light's cable away from the belts and the fan.",
            "The ignition makes a dangerous shock. Never touch the coil or plug wires with the engine cranking or running.",
            "Oil on a hot exhaust can catch fire. Wipe up what spills before you start the engine.",
            "If the timing on the label under the hood differs from this guide, follow the label.",
        ),
        source = "https://charm.li/Honda/1995/Civic%20Coupe%20L4-1.6L%20SOHC%20%28VTEC%29/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Distributor/Service%20and%20Repair/Installation/",
    ),
)
