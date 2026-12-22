package app.otto.garage.guide

import app.otto.garage.playbook.ZC33S

private const val NOT_THE_HYBRID =
    "The 48 volt hybrid Swift Sport sold in Europe from 2020 has a different engine. Follow its owner's manual instead."

private const val ONE_OWNERS_LOG = "https://zc33s.teraren.com/posts"

internal val ZC33S_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "swift-sport-zc33s-spark-plugs",
        title = "Spark plugs on the 1.4 turbo Swift Sport",
        cars = ZC33S,
        signs = "A misfire, a rough idle, a stumble under boost, or old plugs. Each cylinder has its own coil, so a suspect coil can be swapped " +
            "to another cylinder while you are there.",
        difficulty = Difficulty.Easy,
        time = "30 minutes to 1 hour",
        tools = listOf(
            "16 millimeter spark plug socket with an extension",
            "10 millimeter socket",
            "Flat screwdriver for the hose clamps",
            "Torque wrench",
        ),
        parts = listOf("4 iridium spark plugs. The factory plug is the NGK ILZKR7D8, with a gap of 0.7 to 0.8 millimeters"),
        steps = listOf(
            "Let the engine cool. The air filter box sits on top of the engine and has to come off first.",
            "Unplug the air flow sensor, loosen the hose clamps, and pull the hoses off the box.",
            "Remove the box bolts and lift the box off. Cover the open hoses with clean cloth, because the turbo sits behind one of them.",
            "Unplug the first coil, remove its 10 millimeter bolt, and pull the coil straight up.",
            "Blow or wipe any dirt out of the hole, then unscrew the plug with the 16 millimeter socket.",
            "Look at the new plug. If it was dropped or its gap is closed, use another one. Do not bend or clean its iridium tip.",
            "Start the new plug by hand for several turns, then tighten it to 18 newton meters, about 13 foot pounds.",
            "Refit the coil, its bolt, and its connector. Do the other three the same way.",
            "Take the cloths out. Refit the box, and check that each hose is fully on and each clamp is tight. A loose one loses boost.",
            "Plug the air flow sensor in, start the engine, and listen for a smooth idle.",
        ),
        cautions = listOf(
            "Work on a cold engine. The turbo stays hot for a long time.",
            "Do one cylinder at a time, so nothing falls into an open hole.",
            "If a plug feels stiff from the first turn, stop and start it again by hand. It is cross threaded.",
            NOT_THE_HYBRID,
        ),
        source = "$ONE_OWNERS_LOG/zc33s-spark-plug-upgrade/",
    ),
    RepairGuide(
        id = "swift-sport-zc33s-oil-change",
        title = "Engine oil and filter on the 1.4 turbo Swift Sport",
        cars = ZC33S,
        signs = "Oil that is due. Suzuki asks for new oil and a new filter every 10,000 kilometers or 12 months, and sooner in hard use. Worn oil " +
            "can make the turbo's bearing stick.",
        difficulty = Difficulty.Moderate,
        time = "About 1 hour",
        tools = listOf(
            "Floor jack and jack stands",
            "Phillips screwdriver",
            "Socket for the drain plug",
            "65 millimeter oil filter wrench",
            "Torque wrench",
            "Drain pan and rags",
        ),
        parts = listOf(
            "3.3 liters of 5W-30 oil",
            "Oil filter, Suzuki 16510-81404 or its equal",
            "Drain plug washer, 14 by 20 by 1.5 millimeters, Suzuki 09168-14015",
        ),
        steps = listOf(
            "Check that the oil is 5W-30. Suzuki says not to use 0W-16 or 0W-20 in the turbo engine, though the plain 1.2 Swift takes them.",
            "Warm the engine a little, switch it off, then raise the front and support it on jack stands. The nose is low, so the jack may " +
                "need the front wheels on ramps first.",
            "Remove the five Phillips screws in the panel under the engine and swing the panel aside. The drain plug and the filter are " +
                "right behind it.",
            "Put the pan in place, remove the drain plug, and let the oil run until it only drips.",
            "Unscrew the old filter with the pan under it. Check that its rubber ring came off with it.",
            "Fit the drain plug with a new washer and tighten it to 35 newton meters.",
            "Wipe oil on the new filter's rubber ring, screw it on by hand, and tighten it to 14 newton meters.",
            "Pour in 3.3 liters. Without a filter change it takes 3.1.",
            "Run the engine for a few minutes and look for drips at the drain plug and the filter.",
            "Switch the engine off, refit the panel, and lower the car. Check the dipstick on level ground and top up to the full mark.",
        ),
        cautions = listOf(
            "Never get under the car on a jack alone. Use jack stands.",
            "Hot oil burns. Let the engine cool until the oil is only warm.",
            "After a fast or a hilly drive, let the engine idle for about a minute before you switch it off, to protect the turbo.",
            NOT_THE_HYBRID,
        ),
        source = "$ONE_OWNERS_LOG/zc33s-engine-oil-diy-change/",
    ),
    RepairGuide(
        id = "swift-sport-zc33s-gearbox-oil",
        title = "Manual gearbox oil on the 1.4 turbo Swift Sport",
        cars = ZC33S,
        signs = "The shift from first to second catches or refuses, mostly when cold. Three owners report it, two of them from new, and a " +
            "change of oil eased it for all three. A fourth owner's stiff first gear stayed the same. This is for the manual gearbox only.",
        difficulty = Difficulty.Moderate,
        time = "2 to 3 hours the first time",
        tools = listOf(
            "Floor jack and four jack stands",
            "8 millimeter hex bit for the filler plug",
            "10 millimeter square drain plug socket",
            "Torque wrench",
            "Funnel with a long hose, or a fluid pump",
            "Drain pan",
        ),
        parts = listOf(
            "2 liters of manual gearbox oil. Suzuki fills it with its own 75W synthetic gear oil",
            "Thread sealant for the drain plug, ThreeBond 1217G or its equal",
            "Filler plug gasket, Suzuki 11216-77E00",
        ),
        steps = listOf(
            "If the car is under warranty, let the dealer feel the shift first, before you change anything.",
            "Raise the car, support it level on jack stands, and take off the panels under the engine.",
            "Loosen the filler plug with the 8 millimeter hex bit. If it will not move, stop here, with the old oil still in.",
            "Put the pan in place, remove the drain plug, and let the oil run out.",
            "Clean the old sealant off the drain plug, put new sealant on its thread, and tighten it to 23 newton meters.",
            "Fill slowly through the filler hole with the hose or the pump, until oil just runs out of the hole.",
            "Compare what went in with the owner's manual. The 2017 book says 1.65 liters. The books from 2022 on say 1.45.",
            "Fit a new gasket on the filler plug and tighten it to 27 newton meters.",
            "Refit the panels, lower the car, and drive until the gearbox is warm. Shift gently while it is cold.",
        ),
        cautions = listOf(
            "Never get under the car on a jack alone. Use jack stands on level ground.",
            "Oil that is fresh from a drive can burn you. Let it cool until it is only warm.",
            "Do not force a gear in. If second gear grinds when the oil is warm too, have the synchro checked.",
        ),
        source = "$ONE_OWNERS_LOG/mission-oil-change/",
    ),
    RepairGuide(
        id = "swift-sport-zc33s-low-boost",
        title = "Low or missing boost on the 1.4 turbo Swift Sport",
        cars = ZC33S,
        signs = "The car feels flat, or a boost gauge stops well short of its usual peak. With no code, start with the cheap checks, because " +
            "owners and tuners found the cause in the air box or in tuning parts, not in the turbo.",
        difficulty = Difficulty.Easy,
        time = "About 1 hour",
        tools = listOf("OBD2 adapter and this app", "Screwdriver and a 10 millimeter socket", "Flashlight"),
        parts = listOf("Air filter, only if the old one is dirty"),
        steps = listOf(
            "Scan the car and write down any code before you touch the battery. Unplugging the battery erases the codes.",
            "Let the engine cool. Open the air filter box and look at both sides of the filter and at the bottom of the box.",
            "Take out anything loose. One owner's gauge stopped at 0.4, and he found foam strips from the top of the radiator against his filter. " +
                "It reached 1.1 again after he took them out and reset the engine computer, so he could not say which one cured it.",
            "Look at the foam seal over the radiator. If it crumbles, take the loose bits away before they get sucked in.",
            "Follow each hose from the air box to the turbo, the intercooler, and the throttle. Look for a loose clamp, a split, or an oily patch.",
            "If the car has an aftermarket blow-off valve, intake kit, or boost controller, suspect it first. Check how its small hoses are " +
                "connected, or refit the factory part and drive again.",
            "Drive gently, then try full power once on a safe road. Compare the boost or the power with how it was.",
            "If the car is still flat, have a dealer read it. On a tuned car, ask the tuner, because the engine computer can hold boost down " +
                "after it hears knock.",
        ),
        cautions = listOf(
            "Work on a cold engine. The turbo and its pipes stay hot for a long time.",
            "Stop driving hard if you see blue or white smoke, hear a new whine, or lose oil. That can be the turbo itself.",
        ),
        source = "https://minkara.carview.co.jp/userid/3311013/car/3026816/7927485/note.aspx",
    ),
    RepairGuide(
        id = "swift-sport-zc33s-recalls",
        title = "Check the recalls on the 1.4 turbo Swift Sport",
        cars = ZC33S,
        signs = "Hard starting, weak acceleration, or an engine that dies as you drive. A steering wheel that feels loose or knocks. A brake pedal " +
            "that is suddenly hard. Cruise control that does not brake for the car ahead. Suzuki has recalled this car for each of them.",
        difficulty = Difficulty.Easy,
        time = "10 minutes to check. The repairs are free",
        tools = emptyList(),
        parts = emptyList(),
        steps = listOf(
            "Find the chassis number or the VIN on the registration papers. A Japanese chassis number starts with ZC33S.",
            "Type it into Suzuki's recall page for your country, or read it to a Suzuki dealer. A used car keeps its right to the free repair.",
            "Fuel pump. In Japan, recall 5653 covers cars built from August 2017 to April 2022. The plastic wheel in the pump swells and jams, " +
                "and the engine can stall. The dealer fits a new pump. Come with the tank under half full.",
            "Steering wheel. Japan and Australia recalled cars built from June 2022 to January 2023, because the nut that holds the wheel can " +
                "work loose.",
            "Brake booster. Australia recalled cars built from November 2017 to April 2021, because a valve in the vacuum hose can swell and " +
                "make the pedal hard.",
            "Cruise control. In Japan, manual cars built from April 2020 to April 2021 need new software, because the adaptive cruise control " +
                "may not brake.",
            "If the car matches one of these signs and is not on a list, tell the dealer the sign anyway.",
        ),
        cautions = listOf(
            "If the steering wheel moves on its shaft, do not drive. Have the car towed.",
            "If the brake pedal goes hard, push it as hard as you can to stop, then have the car towed.",
            "Leave the adaptive cruise control off until the software is done.",
        ),
        source = "https://www.suzuki.co.jp/recall/car/2025/0529/",
        runsTheEngine = false,
    ),
)
