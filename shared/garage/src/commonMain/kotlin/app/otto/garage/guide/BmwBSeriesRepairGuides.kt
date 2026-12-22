package app.otto.garage.guide

import app.otto.garage.playbook.B46_B48_CARS
import app.otto.garage.playbook.B58_CARS
import app.otto.garage.playbook.FIRST_B58_CARS
import app.otto.garage.playbook.madeIn
import app.otto.garage.playbook.named

private val FIRST_B58_2_3_4_SERIES = FIRST_B58_CARS.named("M240i", "340i", "440i")
private val FIRST_B58_PLUG_CARS = FIRST_B58_CARS.named("M240i", "440i") +
    FIRST_B58_CARS.named("340i").madeIn(2016..2018) + FIRST_B58_CARS.named("540i", "740i").madeIn(2017..2019)
private val B58_OIL_CHANGE_CARS = B58_CARS.named("340i", "440i", "M240i", "M340i", "M440i", "X3", "X4", "Z4").madeIn(2016..2024) +
    B58_CARS.named("540i").madeIn(2017..2023) + B58_CARS.named("740i", "740Li").madeIn(2016..2022)

private val FIRST_B46_PLUG_CARS = B46_B48_CARS.named("230i").madeIn(2017..2021) + B46_B48_CARS.named("330i").madeIn(2017..2018) +
    B46_B48_CARS.named("430i").madeIn(2017..2020) + B46_B48_CARS.named("530i", "X1", "X2", "X3", "X4").madeIn(2016..2019)

internal val BMW_B_SERIES_REPAIR_GUIDES: List<RepairGuide> = listOf(
    RepairGuide(
        id = "b58-spark-plugs-coils",
        title = "Spark plugs and ignition coils",
        cars = FIRST_B58_PLUG_CARS,
        signs = "On the B58, worn plugs or a weak coil show up as a misfire under load or a rough idle. BMW's interval for the " +
            "plugs is 60,000 miles, and a tuned car may need them sooner. The work is mostly taking covers and foam off.",
        difficulty = Difficulty.Moderate,
        time = "About 1.5 hours",
        tools = listOf(
            "10 millimeter socket",
            "E8 and E18 E-Torx sockets",
            "14 millimeter 12-point thin-wall spark plug socket, magnetic if you can get one",
            "Extensions and a long ratchet for the brace bolts",
            "Torque wrench",
            "Spark plug gap gauge",
        ),
        parts = listOf(
            "Six spark plugs, NGK 94201 or BMW 12120040551",
            "Ignition coils, BMW 12138643360, only if one failed or yours are near 80,000 miles",
        ),
        steps = listOf(
            "Let the engine cool all the way down. Loosen the 10 millimeter nut and take the negative cable off the battery.",
            "Pull the engine cover straight up and off. Then take off the triangular covers on both sides.",
            "Remove the four E18 bolts and lift the chassis brace out. They are tight, so use a long ratchet.",
            "Ease the wire out of the rubber insulation, and lift the insulation out.",
            "Remove the seven 10 millimeter screws and the plastic cover, then work the foam out slowly so it doesn't tear.",
            "On each coil, lift the center tab of the plug and pull the grey tab outward to unplug it. Go gently with the clips.",
            "Loosen the E8 bolt on the coil. It stays in the coil. Pull the coil straight up, and keep the coils in order.",
            "Blow or vacuum the dirt out of each plug well, so nothing falls into the engine. Take the old plug out with the 14 millimeter socket, and look for oil, a crack, or a worn tip.",
            "Check the gap on each new plug. This plug comes set at 0.030 inch, which is right for a stock car.",
            "Thread each new plug in by hand, dry, with nothing on the threads. Then tighten it to 23 newton meters.",
            "Push the coils back on, tighten each E8 bolt to 8 newton meters, and plug the connectors in until they lock.",
            "Reconnect the battery and start the engine. If it idles smoothly, switch off and refit the foam, covers, and brace.",
        ),
        cautions = listOf(
            "Work on a cold engine.",
            "The last cylinder, by the firewall, is the hardest to reach. Take your time there.",
            "A cross-threaded plug can ruin the head. If a plug won't spin in by hand, back it out and start again.",
            "Take photos as you go, so every cover goes back where it came from.",
            "BMW may call for new brace bolts, tightened to a torque and then turned by an angle. Look both up for your car before you start.",
            "On a tuned car, ask the tuner which plug and gap to use.",
        ),
        source = "https://www.justinbuice.com/blog/2022/8/22/how-to-replace-you-bmw-f30-battery-gjy2p",
    ),
    RepairGuide(
        id = "b58-oil-filter-change",
        title = "Engine oil and filter",
        cars = B58_OIL_CHANGE_CARS,
        signs = "The car asks for an oil service, or you want to change it sooner because the car is tuned or tracked. On the B58, " +
            "the paper filter can stick or tear on the way out, so the filter comes out in a set way.",
        difficulty = Difficulty.Moderate,
        time = "No time given",
        tools = listOf(
            "32 millimeter socket for the filter cap",
            "Socket for the drain plug. Check the size on your car",
            "Torque wrench",
            "Ramps, or a jack and jack stands",
            "Drain pan that holds at least 8 liters",
            "Torx bits or sockets for the panel under the engine",
            "Funnel, gloves, and shop towels",
        ),
        parts = listOf(
            "Oil filter with a new cap O-ring, MANN HU 6022 z",
            "New drain plug sealing ring",
            "7 liters of 0W-20 oil with the BMW approval in your owner's manual, or 8 liters for a newer xDrive car",
        ),
        steps = listOf(
            "Drive until the engine is warm, then park on level ground and switch off. Put gloves on, because the oil is hot.",
            "Raise the car on ramps or stands. Open the hood and find the tall black filter housing with the hex cap, toward the back of the engine.",
            "Pack shop towels around the housing. Turn the cap two turns to loosen it and stop. Then turn it two turns tight and stop.",
            "Unscrew the cap and lift it out slowly with the filter. If the filter stays behind, turn it two turns each way while you pull it up by hand.",
            "Check that the old filter came out whole. If its base broke off in the housing, stop here.",
            "Take the panel off under the drain plug, remove the plug, and let the oil drain for 10 to 15 minutes.",
            "Fit a new sealing ring and put the drain plug back. On a 340i, 540i, or 740i up to 2019, tighten it to 25 newton meters. On other cars, use the factory torque.",
            "Fit the new O-ring on the cap with a smear of fresh oil, and seat the new filter fully.",
            "Thread the cap on by hand, then tighten it to the same torque as the drain plug: 25 newton meters on those cars, the factory torque on the others.",
            "Lower the car, pour in about 6 liters, cap it, run the engine, and check for drips. Switch off, raise it safely, and refit the panel.",
            "Drive it warm, park level, and leave it idling in park. Run the oil level measurement in the car's menu. Add a little at a time, and stop at full.",
            "Reset the oil service in the car's menu.",
        ),
        cautions = listOf(
            "If the filter breaks and leaves its base in the housing, don't fish for the pieces. BMW says to replace the whole filter housing, which is a big job for a shop.",
            "Never work under a car held up only by a jack.",
            "Don't overfill. Too much oil can damage the engine or the catalytic converter, and there is no dipstick to warn you.",
            "The filter cap is plastic and cracks if you overtighten it.",
            "BMW's chart lists 6.25 liters for the 340i, and 6.5 liters for the 540i and 740i up to 2019. A parts shop lists up to about 7.2 liters for later xDrive cars.",
        ),
        source = "https://www.b58racing.com/guides/b58-oil-change",
    ),
    RepairGuide(
        id = "b48-spark-plugs-coils",
        title = "Spark plugs and ignition coils",
        cars = FIRST_B46_PLUG_CARS,
        signs = "On the four-cylinder B46 and B48, a misfire, a rough idle, or a stumble under load can come from worn or sooty plugs or a " +
            "weak coil. BMW's interval for the plugs is 60,000 miles. Swap two coils first, because that shows which part is bad.",
        difficulty = Difficulty.Moderate,
        time = "No time given",
        tools = listOf(
            "14 millimeter 12-point thin-wall spark plug socket, magnetic if you can get one",
            "Socket or Torx bit for the coil bolts. Check the size on your car",
            "Extension and ratchet",
            "Torque wrench",
            "Vacuum or compressed air, and safety glasses",
        ),
        parts = listOf(
            "Four spark plugs for your VIN, such as BMW 12120040551",
            "Ignition coil for your VIN, only if the swap test shows a bad one",
        ),
        steps = listOf(
            "Let the engine cool all the way down and switch the car off. Take the engine cover off.",
            "If a panel or a brace covers the coils on your car, take a photo and remove it by the factory steps.",
            "Unplug each coil before you pull it. Look for oil or water in the plug, and for bent pins.",
            "Take out the coil bolt. Then turn the coil a little as you pull it straight up. Keep the coils in order.",
            "Check each coil's rubber boot for cracks, and check that the spring sits in the middle of it.",
            "For the swap test, trade the misfiring cylinder's coil with the next one, bolt both down, clear the code, and drive. If the misfire moves, buy a coil and stop here.",
            "For the plugs, clean the dirt out of each well first. Then take the plugs out with the 14 millimeter socket.",
            "Look at the old plugs. Heavy black soot on one points to a mixture problem on that cylinder, not only to an old plug.",
            "Leave the gap alone on a stock car, because these plugs come set. Thread each new plug in by hand.",
            "Tighten plug 12120040551 to 23 newton meters. For another plug, use the torque its maker gives for this engine.",
            "Wipe any fuel or oil off the wells and boots. Push the coils on with a slight turn, and use the factory torque on their bolts.",
            "Plug the coils in until they click, refit the covers, and start the engine. It should idle smoothly with no light.",
        ),
        cautions = listOf(
            "Work on a cold engine.",
            "Never run the engine or test a coil with the coil off its plug. BMW says it can't be used that way.",
            "A cross-threaded plug can ruin the head. If a plug won't spin in by hand, back it out and start again.",
            "If new plugs turn black again, find the cause. An intake leak, a bad injector, and many short cold trips can all do it.",
            "On a tuned car, ask the tuner which plug and gap to use.",
        ),
        source = "https://archive.org/download/BMWTechnicalTrainingDocuments/ST1508%20F48%20Complete%20Vehicle/02_B46%20Engine.pdf",
    ),
    RepairGuide(
        id = "b48-oil-filter-change",
        title = "Engine oil and filter",
        cars = B46_B48_CARS.named("330i").madeIn(2019..2024) + B46_B48_CARS.named("430i").madeIn(2021..2024),
        signs = "The car asks for an oil service, often around 10,000 miles or once a year. Many owners change it sooner, around " +
            "5,000 to 7,500 miles, most of all with a lot of short trips.",
        difficulty = Difficulty.Easy,
        time = "60 to 90 minutes",
        tools = listOf(
            "Socket for the drain plug, often 17 millimeter. Check yours first",
            "Low-profile socket for the filter cap, often 27 millimeter. Check yours first",
            "Torque wrench",
            "Ramps, or a jack and jack stands",
            "Drain pan that holds at least 8 liters",
            "Torx bits for the cover under the engine",
            "Funnel, gloves, and rags",
        ),
        parts = listOf(
            "Oil filter kit with the cap O-ring and drain plug seal, BMW 11428575211",
            "6 liters of 0W-20 oil with the BMW approval in your owner's manual, usually Longlife-17 FE+",
        ),
        steps = listOf(
            "Drive for a few minutes to warm the oil, then park on level ground and switch off.",
            "Raise the car on ramps or jack stands, and open the small cover under the oil pan.",
            "Put the pan under the drain plug, take the plug out, and let the oil drain for 10 to 15 minutes.",
            "Under the hood, find the filter housing on top of the engine. Crack the cap loose and wait a minute, so the oil runs back down.",
            "Unscrew the cap, pull the old filter off, and press the new one on.",
            "Swap the big O-ring on the cap for the new one, and wipe fresh oil on it.",
            "Thread the cap in by hand. Tighten it to 25 newton meters, back it off half a turn, then tighten it to 25 again.",
            "Fit the new seal on the drain plug and tighten it. 25 newton meters is the common figure, but some cars call for 20, so check yours.",
            "Refit the cover, lower the car so it sits level, pour in about 5 liters, and refit the filler cap.",
            "Start the engine and look for drips under the car and around the filter cap.",
            "With the engine warm and the car level, run the oil level measurement in the car's menu. Top up a quarter liter at a time.",
            "Reset the oil service in the menu, and look under the car again in a few days.",
        ),
        cautions = listOf(
            "Never work under a car held up only by a jack.",
            "The oil and the drain plug are hot. Wear gloves.",
            "The filter housing is plastic. Use a torque wrench, not feel.",
            "Don't pour in all 6 liters. The engine holds about 5.25 liters, and too much oil can make it run badly.",
            "Cars from 2025 on use a thinner oil, so this guide leaves them out.",
        ),
        source = "https://www.iconic-garage.com/blogs/bmw-diy/bmw-g20-330i-oil-change-b46-b48-capacity-steps",
    ),
    RepairGuide(
        id = "b58-turbo-clamp-oil-leak",
        title = "Oil leak at the turbo band clamp",
        cars = FIRST_B58_CARS.named("M240i", "340i", "440i", "540i", "740i", "740Li").madeIn(2016..2018),
        signs = "Oil drips from the bottom of the turbo on a B58 built up to September 2017. BMW found that the band clamp on the " +
            "turbo comes loose, and the first fix is to tighten it.",
        difficulty = Difficulty.Moderate,
        time = "No time given",
        tools = listOf(
            "10 millimeter socket",
            "T30 Torx bit with a tool to hold it still",
            "Torque wrench that reads 8.5 newton meters",
            "Feeler gauge",
            "Ramps, or a jack and jack stands",
            "Solvent, shop towels, gloves, and safety glasses",
        ),
        parts = listOf("None, if the clamp still tightens"),
        steps = listOf(
            "Let the engine and the turbo cool all the way down.",
            "Raise the car on ramps or stands, and take the panel off under the engine.",
            "Look at the oil supply line and the oil return line at the turbo. If one of them leaks, fix that line, not the clamp.",
            "If the lines are dry, take the air filter box out and find the bolt on the band clamp around the turbo.",
            "Hold the T30 side of the clamp bolt still.",
            "Tighten the 10 millimeter nut on the other side to 8.5 newton meters.",
            "Measure the gap left in the clamp. It must not be less than 0.5 millimeters.",
            "Clean all the oil off with solvent and a towel, so you can see a new leak.",
            "Refit the air filter box, run the engine, and look again. Then refit the panel.",
        ),
        cautions = listOf(
            "A hot turbo burns badly. Only work on a cold one.",
            "Never work under a car held up only by a jack.",
            "If the gap is under 0.5 millimeters, or the leak comes back, BMW replaces the turbo. Take it to a shop.",
            "Don't tighten the clamp past the torque to stop a leak.",
        ),
        source = "https://static.nhtsa.gov/odi/tsbs/2019/MC-10153738-9999.pdf",
    ),
    RepairGuide(
        id = "b58-charge-pipe",
        title = "Charge pipe, from the turbo to the throttle body",
        cars = FIRST_B58_2_3_4_SERIES,
        signs = "The car loses power all at once with a loud hiss, or sets a low boost code. On the first B58, the plastic pipe " +
            "can crack or its joints can leak, mostly on tuned cars. Check the joints before you buy a pipe.",
        difficulty = Difficulty.Moderate,
        time = "1.5 to 4 hours",
        tools = listOf(
            "Torx bits for the throttle body screws. Check the size on your car",
            "Ratchet and extensions",
            "Pick tool for the connectors and the spring clip",
            "Flat screwdriver",
            "Small torque wrench",
            "Clean engine oil or O-ring grease",
        ),
        parts = listOf(
            "Charge pipe for the first B58, with the three-bolt throttle body flange",
            "New O-rings and a new spring clip if the old ones look worn",
        ),
        steps = listOf(
            "Work on a cold engine. Take the air filter box and its duct out.",
            "On the turbo inlet pipe, take the vacuum line off, unplug the connector on the side, and unclip the wiring.",
            "Take the crankcase vent hose off the top of the valve cover.",
            "Pull the spring clip up at the turbo, and lift the inlet pipe out.",
            "Unplug the pressure sensor and the air temperature sensor on the charge pipe.",
            "Remove the three screws at the throttle body. Pry the plastic retainer free at the lower end, and lift the pipe out.",
            "Move both sensors to the new pipe, and plug every port you won't use. Move the lower O-ring over too, or fit a new one, and oil it lightly.",
            "Push the lower pipe onto the turbo first. Then push the spring clip in until it's fully seated.",
            "Fit the upper pipe, the coupler, and the clamps loosely.",
            "Start with the three throttle body bolts, then tighten the clamps, to the torque on the sheet that came with the pipe.",
            "Plug the sensors in, and refit the inlet pipe, the vent hose, the vacuum line, and the air box.",
            "Pull on the pipe at the turbo to check the clip. Then start the engine, drive it, and listen for a hiss. Check the clamps and plugs again after a week.",
        ),
        cautions = listOf(
            "Later B58 cars use a two-bolt flange. Count the bolts at your throttle body before you order.",
            "A dry O-ring can roll or tear. Most leaks after this job come from the O-ring, the clip, or a clamp, not the pipe.",
            "Each clamp sits behind the raised lip on the pipe. In front of it, the coupler can blow off under boost.",
            "Don't crank the clamps down hard. That can bend the end of the pipe.",
        ),
        source = "https://www.b58racing.com/guides/b58-charge-pipe-install",
    ),
) + BMW_B_SERIES_CHECK_GUIDES
