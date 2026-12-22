package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch

private val ZC32S = listOf(
    CarMatch("Suzuki", setOf("Swift Sport", "Swift Sport ZC32S", "ZC32S"), 2012..2017),
    CarMatch("Suzuki", setOf("Swift"), 2012..2017, liters = 1.6),
)

internal val SUZUKI_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "swift-sport-zc32s-spark-plugs",
        title = "Spark plugs on the 1.6 Swift Sport",
        cars = ZC32S,
        signs = "A misfire, a rough idle, or plugs past their due date. The coils come out in this job too, so it is a good time to swap a " +
            "suspect coil to another cylinder.",
        difficulty = Difficulty.Easy,
        time = "About 1 hour",
        tools = listOf(
            "16 millimeter spark plug socket with an extension",
            "10 millimeter socket",
            "Torque wrench",
            "Flat screwdriver and pliers",
            "Feeler gauge",
            "Compressed air",
        ),
        parts = listOf("4 spark plugs made for the Swift Sport"),
        steps = listOf(
            "Let the engine cool. The air filter box sits on top of the engine and has to move first.",
            "Remove the 10 millimeter bolts, the push rivet, and the cable clip on the air box.",
            "Release the clasps, pull the intake pipe off, and lift the box away. Cover the open intake with a clean cloth.",
            "Mark the coils 1 to 4. Press the clip and unplug the first coil.",
            "Remove the coil's 10 millimeter bolt and pull the coil straight up.",
            "Blow any dirt out of the plug hole, then unscrew the plug with the 16 millimeter socket.",
            "Check that the gap on the new plug is 1.0 to 1.1 millimeters.",
            "Start the new plug by hand for several turns, then tighten it to 25 newton meters.",
            "Refit the coil, its bolt, and its plug. Do the other three the same way.",
            "Take the cloth out, refit the air box and the pipe, and check that every clip is on.",
            "Start the engine and listen for a smooth idle.",
        ),
        cautions = listOf(
            "Work on a cold engine. Hot aluminum threads strip easily.",
            "Do one cylinder at a time, so nothing falls into an open hole.",
            "If a plug feels stiff from the first turn, stop and start it again by hand. It is cross threaded.",
        ),
        source = "https://www.ifixit.com/Guide/2010+2011+2012+2013+2014+2015+2016+2017+Suzuki+Swift+Spark+Plugs+Replacement/150670",
    ),
    RepairGuide(
        id = "swift-sport-zc32s-valve-clearance",
        title = "Check the valve clearance on the 1.6 Swift Sport",
        cars = ZC32S,
        signs = "High miles with no record of a valve clearance check. On this engine the gaps close up as it wears, and a valve with no gap " +
            "can burn. The owner who wrote this up found nearly every valve out of range at 130,000 kilometers.",
        difficulty = Difficulty.Hard,
        time = "Half a day to check, longer to adjust",
        tools = listOf(
            "Feeler gauges that include 0.15, 0.20, 0.25, 0.30, and 0.35 millimeters",
            "Metric socket set",
            "Torque wrench that reads 8 newton meters",
            "Floor jack and jack stands",
            "Degreaser and rags",
        ),
        parts = listOf(
            "Valve cover gasket",
            "4 spark plug hole gaskets",
            "Gasket sealant for the cover",
            "Valve shims, only if a gap is out of range",
        ),
        steps = listOf(
            "Let the engine sit until it is fully cold, and take photos before you remove each part.",
            "Remove the air box, the coils, and the spark plugs, then the valve cover, following the service manual.",
            "Chock the rear wheels, raise one front wheel, and support the car on a jack stand. Put it in sixth gear.",
            "Turn that wheel only in the forward direction, until the cam lobe over the first valve points straight away from it.",
            "Slide a feeler gauge straight into the gap between the lobe and the shim. The right gauge moves with a light, smooth drag.",
            "Write the gap down for each valve. The intake range is 0.18 to 0.22 millimeters, and the exhaust range is 0.28 to 0.32.",
            "Turn the wheel forward to the next valve, and repeat for all sixteen.",
            "If every gap is in range, clean both surfaces, and fit a new cover gasket and new plug hole gaskets. Put sealant where the timing " +
                "chain cover meets the head, then refit the cover. Tighten its bolts a little at a time to 8 newton meters, about 6 foot pounds.",
            "If any gap is out of range, stop here, or change the shims with the special holder tools. A thinner shim makes the gap wider.",
            "Refit the spark plugs, the coils, and the air box, then start the engine and look for oil leaks.",
        ),
        cautions = listOf(
            "Always turn the engine forward. Turning it back can let the timing chain go slack.",
            "Never get under the car on a jack alone. Use a jack stand.",
            "Stop when a cover bolt reaches its stop. Tightening further strips the thread in the head.",
            "Swapping shims needs special tools and exact sums. Take that part to a workshop that knows Suzukis if you are not sure.",
        ),
        source = "https://www.sssoc.co.uk/forum/topic/valve-clearance-adjustment/",
    ),
)
