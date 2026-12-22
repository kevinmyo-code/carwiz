package app.otto.garage.guide

import app.otto.garage.playbook.ZC32S

internal val ZC32S_REPAIR_GUIDES = listOf(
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
        parts = listOf("4 iridium spark plugs, NGK SILFR6A11 or their equal"),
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
    RepairGuide(
        id = "swift-sport-zc32s-gearbox-oil",
        title = "Manual gearbox oil on the 1.6 six-speed Swift Sport",
        cars = ZC32S,
        signs = "Old gearbox oil, or stiff shifts when cold. The owner who wrote this up had a catch going into second gear that new oil did not " +
            "change, so do not count on it to cure one. This is for the manual gearbox only.",
        difficulty = Difficulty.Moderate,
        time = "1 to 3 hours",
        tools = listOf(
            "Floor jack and jack stands",
            "8 millimeter hex bit and 14 millimeter socket",
            "Torque wrench",
            "Drain pan",
            "Funnel with about 60 centimeters of 12 millimeter hose",
        ),
        parts = listOf(
            "2 liters of 75W-80 manual gearbox oil. The car takes 1.8",
            "Drain plug gasket, Suzuki 09168-14015",
            "Filler plug gasket, Suzuki 11216-77E00",
        ),
        steps = listOf(
            "Raise the front of the car, support it on jack stands, and take the left front wheel off.",
            "Unclip the left undercover. Take out the three clips underneath first and the three in the wheel arch last, so it does not drop " +
                "and tear.",
            "Loosen the filler plug with the 8 millimeter hex bit. If it will not move, stop here, with the old oil still in.",
            "Put the pan in place, remove the 14 millimeter drain plug, and let the oil run out.",
            "Fit a new gasket on the drain plug and tighten it to 35 newton meters.",
            "Push the hose well into the filler hole, so it cannot jump out. Pour in small amounts, and wait for each one to run down.",
            "Stop when oil runs out of the filler hole. Screw the filler plug in loosely.",
            "Refit the wheel and lower the car to level ground. Turn the steering fully left to reach the filler plug.",
            "Take the filler plug out again and let the extra oil drip out. A nose-high car takes a little too much.",
            "Fit the new gasket and tighten the filler plug to 27 newton meters. Refit the undercover.",
        ),
        cautions = listOf(
            "Never get under the car on a jack alone. Use jack stands.",
            "Oil that is fresh from a drive can burn you. Let it cool until it is only warm.",
            "Tighten the wheel nuts to the factory value with the car on the ground.",
        ),
        source = "https://minkara.carview.co.jp/userid/3722838/car/3736310/8619176/note.aspx",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "swift-sport-zc32s-cvt-trouble",
        title = "CVT slip, shudder, or noise on the 1.6 Swift Sport",
        cars = ZC32S,
        signs = "An automatic Swift Sport that is slow to pull away, shudders on a paddle downshift, revs high at a steady speed, or growls and " +
            "rattles as it drives. Suzuki knows of three faults inside this CVT and gave a longer warranty in Japan for each. This is for " +
            "the automatic only.",
        difficulty = Difficulty.Easy,
        time = "About 30 minutes to check. The repair is a shop job",
        tools = listOf("OBD2 adapter and this app"),
        parts = emptyList(),
        steps = listOf(
            "Scan the car and write down any transmission code. P0841 and P0965 are the two that Suzuki ties to a worn control valve body.",
            "On a quiet road, note the engine speed at a steady 100 kilometers per hour. One owner's worn CVT ran near 3,000 rpm there, and " +
                "later could not hold the speed.",
            "Note what you feel. A delay as you set off points to the control valve body. Weak acceleration after many paddle shifts points " +
                "to worn pulley hydraulics. A growl or a rattle that comes with driving points to the input shaft bearing.",
            "Find the chassis number and the date the car was first registered.",
            "Ask a Suzuki dealer about the CVT warranty extensions. In Japan they run for ten years from the first registration, so most have " +
                "run out. A dealer elsewhere can say if your country has one.",
            "Each fault has its own build dates. The control valve body covers December 2011 to October 2016, the input shaft bearing December " +
                "2011 to September 2015, and the pulley December 2011 to November 2012.",
            "Ask which part has failed before you agree to a price. One owner was quoted 150,000 yen for a control valve body and 350,000 yen " +
                "for a whole CVT.",
            "If the fluid is changed, use only Suzuki CVTF Green 2. The car holds 6.8 liters. One owner's fluid and filter change helped for a " +
                "while, and then the CVT failed because a pulley was worn.",
        ),
        cautions = listOf(
            "Suzuki says never to put any other fluid in this CVT. It can wreck it.",
            "If the car loses drive or the gear warning light comes on, get off fast roads. It can drop to a mode with very little speed.",
        ),
        source = "https://www.suzuki.co.jp/recall/car/2021/0701/",
    ),
)
