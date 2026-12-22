package app.otto.garage.guide

import app.otto.garage.playbook.miata

private const val CHARM = "https://charm.li/Mazda"

private const val MANUAL_1994 = "$CHARM/1994/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis"

private const val BULLETINS_1994 = "$MANUAL_1994/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins"

internal val MIATA_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "miata-lifter-tick",
        title = "Quiet a ticking lifter",
        cars = listOf(miata(1990..1997)),
        signs = "A fast tick from the top of the engine that follows engine speed, often after the car has sat for weeks or on a cold start. " +
            "These engines have hydraulic lifters, and they tick when oil has drained out of them. It is common and often cures itself. " +
            "The 1999 and later engines have solid lifters, so this does not apply to them.",
        difficulty = Difficulty.Easy,
        time = "About 1 hour, plus an oil change if it is due",
        tools = listOf("Rags", "Tools for an oil change, if it is due"),
        parts = listOf("Engine oil of the grade in the owner's manual, and a filter, if the oil is old or dirty"),
        steps = listOf(
            "Look at the red oil light or the oil gauge first. If the light stays on, or the gauge reads near zero or stays at L, with the engine running, switch off. That is a pressure fault, not a lifter to quiet.",
            "Park on level ground with the engine off, and check the oil on the dipstick. Top it up if it is low.",
            "If the oil is dirty or the change is overdue, change the oil and the filter now.",
            "Warm the engine up to its normal temperature.",
            "Hold the engine between 2,000 and 3,000 rpm until the ticking stops. Do this for 20 minutes at most.",
            "Watch the temperature gauge the whole time. If it climbs past normal, let the engine idle until it comes back down.",
            "If the tick is gone, you are done. Drive the car regularly, because long storage brings it back.",
            "If it still ticks, the cause is a clogged oil pump strainer, a worn oil pump, or a bad lifter. Have the oil pressure measured before you buy any part.",
            "If the pressure is good, a shop takes the valve cover off and tests each lifter with a 0.15 millimeter feeler gauge. Replace only the lifters that fail, not the whole set.",
        ),
        cautions = listOf(
            "Stay with the car while the engine is held at speed, and keep hands and sleeves clear of the belts and the fan.",
            "A deep knock from low in the engine is not a lifter. Switch off and have it looked at.",
        ),
        source = "$BULLETINS_1994/HLA%20-%20Noise%20After%20Long%20Storage/",
    ),
    RepairGuide(
        id = "miata-power-windows",
        title = "Find the fault in a slow or dead power window",
        cars = listOf(miata(1990..1997)),
        signs = "A power window is dead, stops halfway, shakes on the way down, or clicks, thumps, or rattles. Mazda sells the motor and the " +
            "regulator frame as separate parts, so find out which one failed before you buy the whole assembly.",
        difficulty = Difficulty.Moderate,
        time = "1 hour to find the fault, and 2 to 3 more to change the part",
        tools = listOf("Multimeter", "Trim tool", "Screwdrivers and metric sockets", "Tape to hold the glass up", "A helper for the switch"),
        parts = listOf("Only what the checks point to: a fuse, a switch, a motor, a regulator frame, or a glass run channel"),
        steps = listOf(
            "If the window is dead, check its fuse first. If the fuse is good, take the door trim off to reach the motor plug.",
            "Unplug the motor. Have your helper press the switch while you measure at the car's side of the plug. No voltage means a bad plug, wire, or switch, not a bad motor.",
            "If there is voltage, measure the resistance across the motor. An open circuit means the motor is burned out, so replace the motor.",
            "If the fuse had blown, a motor that reads zero ohms is shorted. If the motor reads normal, look for a chafed wire before you fit a new fuse.",
            "If the motor tests good but the glass does not move, the cable guide is broken. Replace the regulator frame.",
            "If a 1992 to 1994 window opens only about 4 inches, look for an upper cable that has come off its clip and blocks the glass.",
            "If the window stops halfway, press the switch and help the glass with your palms. If it then moves on, the rubber channel that the glass slides in is worn or out of line. Adjust or replace the channel.",
            "If the channel is fine, hold the glass still and press the switch for a moment. If the motor spins freely, look at the drive on its shaft. A worn drive flange means a new frame, and a good one means a new motor. If the motor does not spin freely, the regulator is broken or was put together wrong.",
            "If help makes no difference, unplug the motor and measure it. Zero ohms means a bad motor. Any other reading points to a broken frame.",
            "If the glass shakes on the way down, check the regulator cable for slack. Turn its adjustment nuts until the slack is gone, and put thread locker on them. If the cable was not loose, replace the glass channel.",
            "If it clicks as it closes, tighten the regulator mounting bolts to 18 to 26 inch pounds, which is 2 to 2.9 newton meters. If it still clicks, suspect the motor.",
            "If it thumps when fully open, a rubber stopper inside the door has come off. If it rattles when you shut the door with the glass half up, the slide plate is broken and the frame needs replacing.",
            "Before you unbolt anything, tape the glass to the door frame in the closed position so it cannot drop.",
            "After the repair, run the window all the way up and down before you refit the trim.",
        ),
        cautions = listOf(
            "Unplug the motor before you put a hand inside the door. The glass and the cable can trap or cut fingers.",
            "Sheet metal edges inside the door are sharp. Wear gloves.",
            "Never fit a bigger fuse to keep a window going. It can start a fire.",
        ),
        source = "$BULLETINS_1994/Power%20Window%20-%20Troubleshooting%20And%20Repair/Repair%20Procedure/",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "miata-soft-top-and-sill-drains",
        title = "Clean the soft top drains and the sill drains",
        cars = listOf(miata(1990..2005)),
        signs = "Wet carpet or a damp smell after rain, or water that sloshes in the sills when you drive off. Leaves block the drain on each side " +
            "behind the seats, and the water runs inside. Water that stays in the sills rusts these cars from the inside.",
        difficulty = Difficulty.Easy,
        time = "30 to 60 minutes",
        tools = listOf("Flashlight", "Vacuum with a narrow nozzle", "Soft plastic-coated curtain wire or a flexible drain brush", "Small jug of water", "Wooden skewer or a plastic pick"),
        parts = emptyList(),
        steps = listOf(
            "Park on level ground and put the top down.",
            "Find the drain on each side. It is a small cup on the shelf behind the seats, by the seat belt tower.",
            "Pick and vacuum the leaves and dirt out of both cups.",
            "Pour a little water into one cup. It should run out under the car just ahead of the rear wheel.",
            "If the water sits there, feed the soft wire down the drain and work it gently. Do not force it, because a hard push can pull the tube off or split it.",
            "Look at the outlet ahead of the rear wheel. It ends in a rubber flap that traps mud. Reach in from the side and clear it.",
            "Flush with more water until it runs freely, then do the other side.",
            "Now look along the underside of each sill, between the wheels. On 1990 to 1995 cars, there are four drain holes on each side. Clear each hole with the skewer, and expect dirty water.",
            "If a hole has bare or rusty metal, let it dry and touch it up with zinc paint. Do not paint the hole shut.",
            "Lift the carpets and dry them and the pad underneath.",
            "Check the drains again every few months, and more often if you park under trees.",
        ),
        cautions = listOf(
            "Do not crawl under the car. You can reach the outlets and the sills from beside it.",
            "Do not blow compressed air or push stiff wire down the drain. A tube that comes off empties inside the body, where you cannot see it.",
            "If water still comes in with clear drains, check the top, the window seals, and the drains under the windshield.",
        ),
        source = "https://forum.mx5oc.co.uk/t/trying-to-sort-out-cabin-leaks/105026",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "miata-spark-plugs-and-wires",
        title = "Spark plugs and plug wires",
        cars = listOf(miata(1990..2005)),
        signs = "A misfire, a stumble under load or in damp weather, a rough idle, or plugs and wires of unknown age. Worn plug wires are a " +
            "common cause of misfires on these cars, so change them with the plugs.",
        difficulty = Difficulty.Easy,
        time = "30 to 60 minutes",
        tools = listOf("Spark plug socket with an extension", "Torque wrench that reads low values", "Feeler gauge for spark plugs", "Compressed air or a vacuum", "Masking tape and a marker"),
        parts = listOf(
            "4 spark plugs: NGK BKR5E-11 or Denso K16PR-U11. The 2004 and 2005 Mazdaspeed turbo uses its own plug, Denso SK16PR-F8",
            "Plug wire set for your year",
        ),
        steps = listOf(
            "Let the engine cool, and take off the negative battery cable. Label each plug wire with its cylinder, and take a photo.",
            "On 2001 and later cars, two coils sit right on top of two of the plugs, and each feeds one wire. Unplug each coil, pull its wire off, take out its bolt, and lift it straight up. Then lift out the spring and the plug cap under it.",
            "Pull each wire off by its boot with a twist, never by the wire.",
            "Blow or vacuum the dirt out of the plug holes.",
            "Fit the socket squarely on the plug, so you do not crack it, and unscrew it with hand tools only. Oil in a plug hole means the valve cover gasket leaks.",
            "Check the gap of the new plugs. It must be 1.0 to 1.1 millimeters, which is 0.040 to 0.043 inches, or 0.7 to 0.8 millimeters on the Mazdaspeed turbo. Swap a plug that is out of range, and do not bend the fine tip of a Mazdaspeed plug.",
            "On a 1994 car, put a thin film of anti-seize on the threads. Mazda's manuals for the other years do not ask for it.",
            "Start each plug by hand for several turns, then tighten it to 11 to 16 foot pounds, which is 15 to 22 newton meters.",
            "Press each new wire on until it seats, one at a time, in the same place as the old one. Keep the wires in their clips and off hot or moving parts.",
            "On 2001 and later cars, refit the plug caps, the springs, and the coils, and tighten the coil bolts to 70 to 95 inch pounds.",
            "Connect the battery, start the engine, and listen for a smooth idle. If it runs rough, switch off and check the wire order against your photo.",
        ),
        cautions = listOf(
            "Work on a cold engine. Hot aluminum threads strip easily.",
            "Never touch the wires or the coils with the engine running. The voltage is dangerous.",
            "Wires in the wrong place cause a misfire that can damage the catalytic converter.",
        ),
        source = "$CHARM/2005/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Spark%20Plug/Service%20and%20Repair/",
    ),
)
