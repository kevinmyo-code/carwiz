package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch
import app.otto.garage.playbook.E46_M3
import app.otto.garage.playbook.E46_SIXES

private val E46_SEDANS_AND_WAGONS = listOf(
    CarMatch("BMW", setOf("323i", "328i"), 1999..2000),
    CarMatch("BMW", setOf("325i", "325xi", "330i", "330xi"), 2001..2005),
)

internal val BMW_E46_BODY_GUIDES = listOf(
    RepairGuide(
        id = "e46-rear-subframe-check",
        title = "Rear subframe mount crack check",
        cars = E46_SIXES + E46_M3,
        signs = "On every E46, the body metal can crack where the rear axle carrier, also called the rear subframe, bolts on. You may " +
            "hear a click or clunk from the rear when you pull away, shift between drive and reverse, or change gears fast.",
        difficulty = Difficulty.Moderate,
        time = "About 1 hour to look",
        tools = listOf(
            "Jack, two jack stands, and wheel chocks",
            "Bright work light",
            "Wire brush and rags",
            "Small ruler",
            "Phone camera",
        ),
        parts = listOf("None to look. A crack is a job for a body shop or a BMW specialist"),
        steps = listOf(
            "Listen first. Pull away from a stop, shift from drive to reverse and back with your foot on the brake, and change gears " +
                "quickly. Note any click or clunk from the rear.",
            "Park on level, hard ground, and chock the front wheels. Raise the rear at the factory jacking points, and set it on jack stands.",
            "Find the bolts that hold the rear axle carrier up to the body. Start at the left rear one, which is the spot BMW inspects.",
            "Brush the dirt off the body metal around that bolt, in a circle about 6 inches from its center.",
            "Shine the light across the metal and look for a crack. Most start at a weld and grow outward. Look for torn metal or a " +
                "thin line of rust.",
            "Check the metal around the other mounts the same way.",
            "If you find a crack, measure it, and take a clear photo with the ruler next to it.",
            "If you see nothing but the click is there, do not call the car sound yet. Small cracks hide above the bushing. A shop has " +
                "to support the differential and lower the back of the carrier to see them.",
            "Take a crack to a shop that knows the E46. BMW repairs one of 20 millimeters or less with structural epoxy, on cars built " +
                "up to October 2004. A longer one, or any crack on a later car, needs the panel replaced.",
        ),
        cautions = listOf(
            "Never go under the car on a jack alone. Use jack stands on both sides.",
            "Do not undo the carrier bolts at home. The carrier and the differential are heavy, and they drop when the bolts come out.",
            "A crack grows. Do not drive hard with one, and get it repaired soon.",
            "BMW once paid for this inspection and repair under a class action settlement. That offer had a time limit and ended years ago.",
        ),
        source = "https://charm.li/BMW/2001/330i%20Sedan%20%28E46%29%20L6-3.0L%20%28M54%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/" +
            "All%20Technical%20Service%20Bulletins/Body%2FDrivetrain%20-%20Rear%20Axle%20Support%20Inspection%20Procedure/",
    ),
    RepairGuide(
        id = "e46-blower-final-stage",
        title = "Heater fan final stage unit, or blower resistor",
        cars = E46_SIXES + E46_M3,
        signs = "On the E46, the final stage unit behind the glovebox fails, so the heater and air conditioning fan stops, sticks at one " +
            "speed, or changes speed by itself. It can also keep running with the car off and drain the battery.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf(
            "Phillips screwdriver",
            "Long T20 Torx screwdriver, not a bit on a socket",
            "Pick tool",
            "Plastic trim tool",
            "Work light",
        ),
        parts = listOf(
            "Final stage unit from BMW or an original equipment maker such as ACM. BMW no longer allows the old part, 64 11 6 923 204, in the E46",
            "Cabin filter, if yours is dirty",
        ),
        steps = listOf(
            "Rule out a false fault first. If the fan quit right after someone unplugged the climate control panel, pull fuse 50 and " +
                "put it back. BMW says that this wakes the fan up with no new part.",
            "Switch the ignition off and take the key out. Open the glovebox and empty it.",
            "Remove the three Phillips screws along the top of the glovebox opening, the one at the lower right, and the two at each " +
                "hinge bracket. Push out the pins of the strap and the damper, and take the glovebox out.",
            "Remove the screw at each side of the glovebox frame. Pull the frame out, and unplug its light and the flashlight charger.",
            "Pull the panel below the glovebox down and toward you, and unplug its light. If an air duct for the footwell is in the way, unlock it and lift it out.",
            "Find the small flap motor in front of the final stage unit. Remove its two T20 screws, ease its rod off with a pick, " +
                "unplug it, and set it aside.",
            "Squeeze the two tabs and pull the plug off the final stage unit. Look at the plug for brown or melted plastic.",
            "Look for screws that hold the unit, and remove them if your car has them. Then press the small lock and slide the unit out.",
            "Slide the new unit in until it locks, refit any screws, and push the plug on.",
            "Put the rod back on the flap motor, plug the motor in, and fit its two screws. A bit of tape holds the top screw on the screwdriver.",
            "Switch the ignition on and try every fan speed before you put the glovebox back.",
            "Refit the air duct, the lower panel, the frame, and the glovebox in reverse order.",
        ),
        cautions = listOf(
            "The final stage unit is a heat sink. Let it cool before you touch it.",
            "The flap rod and its clip are thin plastic. Pry gently.",
            "If the plug is burned, repair it too, or the new unit can fail the same way.",
            "If the fan still does not run with a new unit, test the fan motor next.",
        ),
        source = "https://www.1aauto.com/how-to-replace-blower-motor-resistor-01-05-bmw-325-xi/video/46152",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "e46-front-window-regulator",
        title = "Front window regulator, sedan and wagon",
        cars = E46_SEDANS_AND_WAGONS,
        signs = "On the E46, the window regulators break often. You hear a loud crack or crunch in the door, and the window drops, " +
            "sticks partway, or goes down and will not come back up.",
        difficulty = Difficulty.Hard,
        time = "2 to 3 hours",
        tools = listOf(
            "Plastic trim tools",
            "T20 and T30 Torx bits",
            "8 and 10 millimeter sockets",
            "Razor knife",
            "Strong tape, or two wedges, to hold the glass",
            "Torque wrench",
        ),
        parts = listOf(
            "Window regulator for that door",
            "New self-locking nuts for the regulator",
            "New bolts for the door airbag",
            "Butyl sealing strip, if the old one no longer sticks",
        ),
        steps = listOf(
            "If the window still moves, stop it when it is open about 14 centimeters. The clamp screws of the glass can be reached there.",
            "Switch the ignition off and take the key out. Disconnect the negative battery cable in the trunk, cover the battery post, " +
                "and wait at least one minute, because the door holds an airbag.",
            "Pry off the mirror switch, the trim strip, and the covers under the armrest with a plastic tool.",
            "Remove the five T20 screws of the door panel, and note where the longer one goes. Pull the panel off its clips, lift it " +
                "off the lock button, unhook the handle cable, and unplug the wires.",
            "Remove the 10 millimeter bolts of the door airbag and unplug it. Lay it down somewhere safe with the cushion side up.",
            "Cut the sticky bead slowly with the razor, and peel the foam barrier back in one piece. Unscrew the small control module if it is in the way.",
            "Loosen the two screws that clamp the glass, but leave them in. Slide the glass to the top by hand, and tape or wedge it there.",
            "Unplug the window motor, free its wire, and remove the 10 millimeter nuts of the regulator. Feed the regulator out " +
                "through the opening at the bottom of the door, front end first.",
            "Move the motor to the new regulator, and tighten its T30 screws to 4.5 newton meters.",
            "Fit the regulator with new nuts at 9.5 newton meters, and plug in the motor. Lower the glass into its clamps, and " +
                "tighten the clamp screws to 8 newton meters.",
            "Press the foam barrier back down all the way round. A gap lets rain into the car.",
            "Fit the airbag with new bolts at 8.5 newton meters, and push its plug in until it snaps. Refit the panel, the handle cable, and the trim.",
            "Keep your head and arms away from the door airbag and reconnect the battery. Switch the ignition on, check that the " +
                "airbag light goes out, and run the window up and down.",
            "Try both door handles and the lock with the door open before you shut it.",
        ),
        cautions = listOf(
            "The door airbag can injure you. BMW wants only trained people to work on it, so take the car to a shop if you are not sure.",
            "Never turn the ignition on while the airbag is unplugged. It sets a fault that keeps the airbag light on.",
            "Never fit an airbag that fell from more than half a meter.",
            "Hold the glass with tape or wedges before you loosen the regulator. It can drop on your hand.",
            "This is for a sedan or wagon. The doors of a coupe or convertible are different.",
        ),
        source = "https://www.1aauto.com/how-to-replace-front-window-regulator-2001-05-bmw-325xi/video/50935",
        runsTheEngine = false,
    ),
)
