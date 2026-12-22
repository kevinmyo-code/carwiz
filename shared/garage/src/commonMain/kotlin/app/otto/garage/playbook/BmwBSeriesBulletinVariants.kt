package app.otto.garage.playbook

private const val PURGE_VALVE_UNDER_WARRANTY =
    "The purge valve on these BMWs, which feeds fuel tank vapor to the engine, can fail with age, BMW found. Signs are " +
        "a hard start, a rough idle, and a metallic noise from the valve. Test: with the engine warm and idling, close " +
        "off the line from that valve to the engine for a moment; if the short-term fuel trim falls back toward zero, " +
        "the valve leaks. A plug-in hybrid stops its engine at idle, so leave that to a shop. Fix: a new valve. BMW " +
        "extended its warranty to 15 years or 150,000 miles on the cars it lists by VIN, so ask a dealer before you pay."

private val PURGE_VALVE_WARRANTY_VARIANTS =
    PURGE_VALVE_WARRANTIES.map { PlaybookVariant(it.cars, codes("P0171", "P0441"), PURGE_VALVE_UNDER_WARRANTY, it.source) }

internal val BMW_B_SERIES_BULLETIN_VARIANTS: List<PlaybookVariant> = PURGE_VALVE_WARRANTY_VARIANTS + listOf(
    PlaybookVariant(
        FIRST_PURGE_VALVE_WARRANTY.cars,
        codes("P0171", "P0441"),
        "On B46, B48, and B58 BMWs built up to March 2019, BMW found the purge valve, which feeds fuel tank vapor to the " +
            "engine, can break inside and leak. Test: listen near the valve for very loud clicking. With the engine warm " +
            "and idling, close off the line from the valve to the engine; if the short-term fuel trim falls back toward " +
            "zero, the valve leaks. A shop can look inside it with a borescope. Fix: a new purge valve. In bulletin " +
            "${FIRST_PURGE_VALVE_WARRANTY.number}, BMW extended its warranty to 15 years or 150,000 miles on the cars it " +
            "lists by VIN, so ask a dealer before you pay.",
        PURGE_VALVE_BREAKS.source,
    ),
    PlaybookVariant(
        listOf(
            CarMatch("BMW", setOf("X3"), 2018..2020),
            CarMatch("BMW", setOf("X4"), 2019..2020),
            CarMatch("BMW", setOf("530i", "530i xDrive"), 2017..2020),
            CarMatch("BMW", setOf("540i", "540i xDrive"), 2018..2020),
        ),
        codes("P0442", "P0456"),
        "On these X3, X4, and 5 Series cars, BMW found the fuel vapor leak detector, the NVLD module by the charcoal " +
            "canister, or its hose can fail with age and leak. Test: tighten or replace the fuel cap first and clear the " +
            "code. If it comes back, ask for a smoke test that includes the leak detector. Fix: a new leak detector with " +
            "its hose. BMW extended its warranty to 15 years or 150,000 miles on the cars it lists by VIN, so ask a dealer " +
            "first. On an X3 or 5 Series built by October 20, 2017, also ask about the free fix for the detector's " +
            "temperature sensor.",
        Bulletin("BMW", "SI B01 09 21", 11035498),
    ),
    PlaybookVariant(
        TANK_VENT_LINE.cars,
        codes("P0441"),
        "On X3 and X4 cars built up to March 10, 2021, BMW found that the vent line inside the fuel tank can come " +
            "loose, so raw fuel runs into the charcoal canister and the leak detector. Test: have a shop check for " +
            "liquid fuel in the charcoal canister and in the leak detector's pressure switch in the right rear wheel " +
            "well. A BMW scanner may show 190F08 or 191C02. Fix: a shop lifts the fuel pump unit out, clips the vent " +
            "line back in, and replaces any vapor part that got soaked. With a strong fuel smell, don't park it in a " +
            "garage.",
        TANK_VENT_LINE.source,
    ),
    PlaybookVariant(
        CRANKCASE_VALVE_WARRANTY.cars,
        codes("P0171", "P0172", "P0300", "P0306"),
        "On the first B58 engine, BMW found the rubber diaphragm in the crankcase vent valve, on the valve cover, can " +
            "split. Signs are blue or white smoke after a cold start, a high whistle under the engine cover at idle, and " +
            "a cylinder 6 misfire. Test: a shop with a BMW scanner measures the crankcase vacuum; about 100 millibars " +
            "instead of 50 means a bad valve. Fix: BMW's valve kit, part 11 12 1 025 447, not a whole valve cover. BMW extended this " +
            "valve's warranty to 15 years or 150,000 miles on the cars it lists by VIN, so ask a dealer before you pay.",
        CRANKCASE_VALVE_WARRANTY.source,
    ),
    PlaybookVariant(
        RICH_IN_WINTER.cars,
        codes("P0172"),
        "On B46 four-cylinder BMWs built up to July 15, 2018, BMW traced a rich code in cold weather to cold starts " +
            "and short trips. The engine never warms fully, so fuel-heavy vapor isn't all drawn off, and the " +
            "computer's check was too sensitive. A BMW scanner shows 118002. Test: ask about short drives, and have a " +
            "shop check the mixture at warm idle, since other rich causes are possible. Fix: change the oil and filter " +
            "with the engine warm, then have a dealer update the software. BMW says to replace no parts unless a test " +
            "finds a real failure.",
        RICH_IN_WINTER.source,
    ),
    PlaybookVariant(
        VANOS_SOFTWARE.cars,
        codes("P0011", "P0012", "P0014", "P0015", "P0016", "P0017"),
        "On B46 and B58 BMWs built up to March 14, 2018, BMW found an engine computer software error that logs cam " +
            "timing faults and makes the engine run rough at idle and on the road. A BMW scanner shows codes such as " +
            "130104, 130108, 130304, 130308, or 130E20. Only software versions 17-07-5 and 17-11-5 have the error. Test: " +
            "ask a dealer or a BMW shop to read the car's software level before anyone buys a VANOS part. Fix: a " +
            "software update. If the software is newer, check the oil level first, then test the VANOS solenoids.",
        VANOS_SOFTWARE.source,
    ),
    PlaybookVariant(
        WASTEGATE_HARNESS.cars,
        codes("P0046", "P0299"),
        "On B46, B48, and B58 BMWs built up to July 31, 2016, BMW found that electrical noise in the engine sensor " +
            "harness upsets the signal that says where the wastegate is. The wastegate sets the turbo's boost. The car " +
            "loses power and the check engine light comes on; a BMW scanner shows 123411 or 123412. Test: the harness " +
            "carries a part number that starts with 12 51 8, and the index after it shows if it is the old version, so a " +
            "BMW shop can check it by eye. Fix: the updated engine sensor harness, not a turbo.",
        WASTEGATE_HARNESS.source,
    ),
    PlaybookVariant(
        WASTEGATE_CORROSION.cars,
        codes("P0046", "P0299"),
        "On all-wheel-drive M340i, M440i, and M240i cars built before June 1, 2024, BMW found the turbo's wastegate " +
            "lever can rust and bind, so the turbo can't set its boost. A BMW scanner shows 123432, 123433, or 123511. " +
            "Test: with the engine cold and off, look at the wastegate lever on the turbo with a light or a small " +
            "camera; rust around its pivot points here, and a shop can check that it moves freely. Fix: if the lever " +
            "binds, BMW replaces the whole turbo and fits a new steering cover that shields it better. Ask about " +
            "warranty before you pay.",
        WASTEGATE_CORROSION.source,
    ),
    PlaybookVariant(
        listOf(
            CarMatch("BMW", setOf("X2"), 2019..2022, liters = 2.0),
            CarMatch("BMW", setOf("M235i", "M235i xDrive"), 2020..2023, liters = 2.0),
        ),
        codes("P0046", "P0299"),
        "On the X2 M35i and the M235i Gran Coupe built up to March 2023, BMW found the electric controller that moves " +
            "the turbo's wastegate can fail inside. The dash shows a drivetrain malfunction, the turbo shuts off, and " +
            "the car feels slow. It does not cover the other X2 models. Test: on a short, safe pull, watch boost in live " +
            "data; boost that stays near zero with a wastegate code points to the controller. Fix: a new wastegate " +
            "controller. BMW extended its warranty to 15 years or 150,000 miles on the cars it lists by VIN, so ask a " +
            "dealer before you pay.",
        Bulletin("BMW", "SI B01 02 25", 11018562),
    ),
    PlaybookVariant(
        listOf(CarMatch("BMW", setOf("530e", "530e xDrive"), 2018..2020)),
        codes("P0045", "P0046", "P0299"),
        "On the 2018 to 2020 530e, BMW found that the plug on the turbo's electric wastegate motor can lose contact at " +
            "a pin. The engine loses power and warning lights come on. Test: first ask a dealer whether a software " +
            "campaign is still open, since BMW does that one instead. If not, with the engine cold and off, have a " +
            "shop look at the motor's plug and pins for discoloration. Fix: if they are discolored, a new plug, pins, " +
            "and motor. If they look clean and the motor failed, only the motor. BMW extended its warranty to 15 years " +
            "or 150,000 miles on the cars it lists by VIN.",
        Bulletin("BMW", "SI B01 07 21", 10199286),
    ),
    PlaybookVariant(
        FROZEN_THROTTLE.cars,
        codes("P0638", "P2112"),
        "On the 2020 X1, X2, 228i, and M235i and the 2019 X2 M35i, built up to November 9, 2019, BMW found the throttle " +
            "can freeze shut when the car sits at 23 degrees Fahrenheit or colder. The engine light comes on, and the " +
            "engine won't go past about 800 to 1,200 rpm. A BMW scanner shows 10170C or 100213. Test: ask how cold it was. " +
            "If the fault came right after a cold start and is gone once the engine is warm, ice is likely, not a bad " +
            "throttle. Fix: a dealer software update that moves the throttle several times during a cold start to break " +
            "the ice.",
        FROZEN_THROTTLE.source,
    ),
    PlaybookVariant(
        HIGH_IDLE_AT_ALTITUDE.cars,
        codes("P0507"),
        "On B46 four-cylinder BMWs built through June 30, 2017, BMW found a software error that lets the warm idle climb " +
            "now and then to about 1,200 rpm, mostly above 5,000 feet, and turns on the check engine light. A BMW " +
            "scanner shows 1E0001. Test: ask how high the driver lives or was driving, then watch the idle speed with " +
            "the engine warm; a high idle that comes and goes in the mountains fits. Fix: a dealer software update. If " +
            "the software is already newer, look for an air leak as on any car.",
        HIGH_IDLE_AT_ALTITUDE.source,
    ),
    PlaybookVariant(
        CRANK_WHEEL_SOFTWARE.cars,
        codes("P0315"),
        "On 2019 and 2020 BMWs that left the factory with the July 2019 software or later, BMW found the check for the " +
            "crankshaft sensor wheel was too strict. The check engine light comes on, but the car drives normally. A BMW " +
            "scanner shows 213A2B. Test: ask about shaking or stalling, and look at the misfire counts in live data; a " +
            "smooth engine with no misfires fits this. Fix: a dealer software update. BMW says a new crankshaft sensor " +
            "won't cure it, so don't start there.",
        CRANK_WHEEL_SOFTWARE.source,
    ),
    PlaybookVariant(
        HYBRID_MISFIRE_SOFTWARE.cars,
        codes("P0300", "P0301", "P0302", "P0303", "P0304"),
        "On 330e, 530e, and X3 xDrive30e plug-in hybrids built from September 24, 2018 to August 30, 2022, BMW found " +
            "engine computer software that can misjudge the mixture as too rich, which can lead to misfires under moderate " +
            "throttle. Cylinder 1 is always in the list. A BMW scanner shows 140110. Test: look at the freeze frame; a " +
            "cylinder 1 misfire at medium load on a car that otherwise runs smoothly fits this. Fix: newer software. BMW " +
            "made it a free service action, so ask a dealer if yours is still open. If the misfire returns after it, have " +
            "the dealer take it up with BMW.",
        HYBRID_MISFIRE_SOFTWARE.source,
    ),
    PlaybookVariant(
        G60_G70_SOFTWARE.cars,
        codes("P0171", "P0172"),
        "On the newest 540i and 740i, the 2024 and later 5 Series and the 2023 and later 7 Series, BMW found engine " +
            "computer software that logs a lean or a rich mixture, sometimes with uneven combustion. A BMW scanner " +
            "shows 034AA5 or 034AA8. Test: ask a dealer for the car's software level, and read the freeze frame for " +
            "when the fault set. Fix: a dealer update, released in July 2025 for the 7 Series and in November 2025 for " +
            "the 5 Series. These are newer cars, so check the warranty and let the dealer diagnose it before anyone " +
            "buys parts.",
        G60_G70_SOFTWARE.source,
    ),
    PlaybookVariant(
        LOST_CRANK_SIGNAL.cars,
        codes("P0335", "P0336", "P0420"),
        "On BMWs built through February 2019 with the B46, N20, N26, or N55 engine, BMW found that a crankshaft sensor " +
            "signal that drops out while driving can damage the catalytic converter. A BMW scanner shows 160001 or 160020 " +
            "with 11A002. If yours was built in May or June 2018, first ask a dealer about recall 18V-465, which replaces " +
            "that sensor for free. Test: read the freeze frame; a crankshaft fault above 1,000 rpm counts. Then check the " +
            "sensor's plug and wires. Fix: repair the wiring or replace the crankshaft sensor first, then have a shop look " +
            "inside the converter, and update the software. A new converter alone can fail again.",
        LOST_CRANK_SIGNAL.source,
    ),
    PlaybookVariant(
        COLD_START_TIMING.cars,
        codes("P050B"),
        "On X1 and X2 cars with the B46 engine, BMW found a software error that makes the engine run rough for the first " +
            "moments after a cold start, while it heats the catalytic converter. At a low idle it can stall when you " +
            "shift into drive or reverse, and then it restarts normally. A BMW scanner shows 151001. Test: start it " +
            "after a night outside and watch the idle speed; if it runs rough only while cold and smooths out as it " +
            "warms, this fits. Fix: a dealer software update, before anyone buys plugs or coils.",
        COLD_START_TIMING.source,
    ),
    PlaybookVariant(
        THERMOSTAT_WIRING.cars,
        codes("P0597", "P0598", "P0599"),
        "On the early X1 28i, from 2016 and 2017, BMW found the wiring to the electrically heated thermostat can get " +
            "damaged, and coolant can creep into the harness. The dash may warn that the engine is overheating. A BMW " +
            "scanner shows 1D2401, 1D2402, or 1D2404. Test: with the engine cold, unplug the thermostat, look for " +
            "coolant in the plug, and check the coolant for an odd color. Fix: the thermostat comes with its bracket " +
            "and water pump as one part. If those show corrosion, BMW's bulletin calls for a new engine, so have a BMW " +
            "shop check first. If the temperature climbs, stop the engine.",
        THERMOSTAT_WIRING.source,
    ),
    PlaybookVariant(
        B46_B48_CARS.named("230i", "430i").madeIn(2017..2019) + B46_B48_CARS.named("330i").madeIn(2017..2018),
        codes("P0217"),
        "On 2, 3, and 4 Series cars built from April 4, 2015 to October 1, 2018, BMW found that the coolant vent line " +
            "can break at its quick coupling on the cylinder head, and the coolant runs out. Lost coolant can overheat " +
            "the engine. Test: with the engine cold, check the coolant level, then follow the thin hose from the " +
            "expansion tank to the cylinder head and look for white crust, wetness, or a cracked coupling. Fix: a new " +
            "vent line. BMW ran a free service action, so ask a dealer if yours is still open. If the temperature " +
            "climbs, stop the engine.",
        Bulletin("BMW", "SI B17 01 21", 10214256),
    ),
    PlaybookVariant(
        listOf(
            CarMatch("BMW", setOf("530i", "530i xDrive"), 2017..2019),
            CarMatch("BMW", setOf("530e", "530e xDrive"), 2018..2020),
            CarMatch("BMW", setOf("740e", "740e xDrive"), 2017..2019),
        ),
        codes("P0217"),
        "On the 2017 to 2019 530i and 740e and the 2018 to 2020 530e, BMW found that the plastic quick connector on " +
            "the breathing line from the cylinder head to the coolant expansion tank can get brittle, crack, and leak " +
            "coolant. Lost coolant can overheat the engine. Test: with the engine cold, check the coolant level and " +
            "look for crust or drips along that thin line and under the car. Fix: a new line. BMW extended the " +
            "warranty on it to 10 years or 120,000 miles on the cars it lists by VIN, so ask a dealer. If the " +
            "temperature climbs, stop the engine.",
        Bulletin("BMW", "SI B01 05 25", 11018561),
    ),
    PlaybookVariant(
        (B46_B48_CARS.named("330i", "Z4").madeIn(2019..2026) + B46_B48_CARS.named("430i").madeIn(2021..2026) +
            B46_B48_CARS.named("X3", "X4", "530i").madeIn(2020..2026)),
        codes("P0217"),
        "On newer four-cylinder 3, 4, and 5 Series, X3, X4, and Z4 cars, BMW found coolant can leak from the oil " +
            "filter housing. The seal can press too hard on a small insert, which deforms and leaks. Only the B46D and " +
            "B48P engine versions are listed, so check the engine code. Test: with the engine cold, check the coolant " +
            "level, then look with a light below the oil filter for wetness or dried crust. A shop can pressure test " +
            "the system. Fix: BMW fits new seals and a redesigned insert, not a whole new housing. If the temperature " +
            "climbs, stop the engine.",
        Bulletin("BMW", "SI B11 10 25", 11026946),
    ),
    PlaybookVariant(
        B58_CARS.named("M340i", "M440i", "540i", "X5", "X6", "X7").madeIn(2021..2021),
        codes("P0217", "P0562"),
        "On six-cylinder BMWs built from September 2020 to May 24, 2021, BMW found that the pulley on the coolant pump can " +
            "crack. The drive belt then comes off the pump and the alternator, so the battery stops charging and the engine " +
            "can overheat. Test: with the engine off and cool, look at the drive belt and that pulley for a crack, or for a " +
            "belt that is frayed or off. Fix: a new coolant pump. BMW does it free as a service action, which is not a " +
            "recall, so give a dealer your VIN. If the battery or temperature warning comes on, stop and switch off.",
        Bulletin("BMW", "SI B11 05 21", 11012077),
    ),
    PlaybookVariant(
        B46_B48_CARS.named("230i", "430i", "530i", "X1", "X2", "X3", "X4").madeIn(2016..2019) +
            B46_B48_CARS.named("330i").madeIn(2017..2018) +
            B58_CARS.named("M240i", "340i", "440i", "540i", "740i", "740Li", "X3", "X4", "X5", "X7").madeIn(2016..2019),
        codes("P0562"),
        "On these BMWs, BMW found that the rubber in the crankshaft's vibration damper, the pulley that drives the belt, can " +
            "tear. Signs are vibration, rough running, or a grinding noise, and a warning that the battery isn't charging or " +
            "the engine is too hot. A BMW scanner may show 210601. Test: with the engine off, look for cracks in the rubber " +
            "ring of that pulley. A shop then takes the belt off and checks that the alternator and pump pulleys turn freely. A " +
            "slight grinding sound from the alternator is normal. Fix: a new damper and a new belt together. If the belt comes off, " +
            "stop the engine.",
        Bulletin("BMW", "SI B11 01 19", 10163027),
    ),
    PlaybookVariant(
        (B46_B48_CARS + B58_CARS).named("X3").madeIn(2018..2018),
        codes("P0442", "P0455"),
        "On X3 cars built from July 13, 2017 to May 5, 2018, BMW found that the engine wiring can rub through the tank vent " +
            "line, the hose that carries fuel tank vapor to the engine. BMW names no code for it. Test: tighten the fuel cap " +
            "first. Then, with the engine off and cool, take the engine cover off and look where the wiring's ribbed tube " +
            "touches that line. Fix: BMW fits a spacer, or a new line if yours is worn. It's a free service action, not a " +
            "recall, so give a dealer your VIN. With a fuel smell, keep sparks away and don't park it in a garage.",
        Bulletin("BMW", "SI B13 02 19", 10160250),
    ),
)
