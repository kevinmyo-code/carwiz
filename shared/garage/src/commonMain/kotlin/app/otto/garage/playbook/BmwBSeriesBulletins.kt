package app.otto.garage.playbook

import app.otto.model.Fuel

private val B46_IN_2_3_4_SERIES = B46_B48_CARS.named("230i", "330i", "430i")
private val B46_X1 = B46_B48_CARS.named("X1")
private val B46_X2 = B46_B48_CARS.named("X2")
private val B46_530I = B46_B48_CARS.named("530i")
private val B46_GRAN_COUPE = B46_B48_CARS.named("228i", "228", "M235i", "M235")
private val B58_IN_2_3_4_SERIES = B58_CARS.named("340i", "440i", "M240i")
private val B58_7_SERIES = B58_CARS.named("740i", "740Li")
private val X3_AND_X4 = (B46_B48_CARS + B58_CARS).named("X3", "X4")
private val X3_AND_X4_WITH_M_MODELS = X3_AND_X4.inEveryTrim()
private val B58_X5_TO_X7 = B58_CARS.named("X5", "X6", "X7")
private val G20_3_SERIES = B46_B48_CARS.named("330i").madeIn(2019..2026) + M340I_BY_EITHER_NAME
private val B58_640I_GRAN_TURISMO = CarMatch("BMW", setOf("640xi", "640i xDrive Gran Turismo"), 2018..2019)

private val FIRST_B46_B48 = (B46_IN_2_3_4_SERIES + B46_530I + B46_X1).madeIn(2016..2018)
private val FIRST_B58 = (B58_IN_2_3_4_SERIES + B58_7_SERIES + B58_CARS.named("540i")).madeIn(2016..2018)

private val PURGE_VALVE_CODES = bmwCodes("118001", "118401", "190F08", "191C02", "195014")
private const val PURGE_VALVE_WEARS =
    "the purge valve, which feeds fuel tank vapor to the engine, can develop faults with age, with hard starts, a rough idle, " +
        "and a metallic noise from the valve, and BMW extended its warranty to 15 years or 150,000 miles on the cars it lists by VIN, " +
        "so ask a dealer before you pay"

private fun purgeValveWarranty(number: String, nhtsaId: Int, cars: List<CarMatch>) =
    BmwBulletin(number, nhtsaId, cars, PURGE_VALVE_CODES, PURGE_VALVE_WEARS)

internal val PURGE_VALVE_WARRANTIES = listOf(
    purgeValveWarranty(
        "SI B01 03 24",
        11035497,
        X3_AND_X4_WITH_M_MODELS.named("X3").madeIn(2018..2024) + X3_AND_X4_WITH_M_MODELS.named("X4").madeIn(2019..2025) +
            B58_CARS.named("X5", "X6").madeIn(2019..2023) + B58_CARS.named("X7").madeIn(2019..2022) +
            B58_7_SERIES.madeIn(2020..2022) + G20_3_SERIES.madeIn(2019..2024) +
            (B46_B48_CARS + B58_CARS).named("Z4").madeIn(2019..2025) + B46_530I.madeIn(2018..2023) + B58_CARS.named("540i").madeIn(2017..2023) +
            B58_640I_GRAN_TURISMO,
    ),
    purgeValveWarranty("SI B01 04 19", 11008102, B46_IN_2_3_4_SERIES.madeIn(2017..2017) + B46_X1.madeIn(2016..2017)),
    purgeValveWarranty("SI B01 04 24", 11009011, B46_530I.madeIn(2017..2017)),
    purgeValveWarranty(
        "SI B01 01 26",
        11032729,
        B58_CARS.named("840i").madeIn(2020..2025) + (B46_B48_CARS + B58_CARS).named("430i", "M440i").madeIn(2021..2024) +
            (B46_B48_CARS + B58_CARS).named("230i", "M240i").madeIn(2022..2025),
    ),
    purgeValveWarranty(
        "SI B01 14 25",
        11032734,
        listOf(
            CarMatch("BMW", setOf("X3"), 2020..2023, fuel = Fuel.PlugInHybrid),
            CarMatch("BMW", setOf("X5"), 2021..2023, fuel = Fuel.PlugInHybrid),
            CarMatch("BMW", setOf("330e", "330e xDrive"), 2021..2024),
            CarMatch("BMW", setOf("530e", "530e xDrive"), 2018..2023),
        ),
    ),
    purgeValveWarranty(
        "SI B01 13 25",
        11024201,
        listOf(
            CarMatch("BMW", setOf("330e"), 2016..2018),
            CarMatch("BMW", setOf("740e", "740e xDrive"), 2017..2019),
            CarMatch("BMW", setOf("i8"), 2019..2019),
        ),
    ),
)

internal val FIRST_PURGE_VALVE_WARRANTY = purgeValveWarranty(
    "SI B01 02 24",
    11000578,
    B46_IN_2_3_4_SERIES.named("330i").madeIn(2018..2018) + (B46_IN_2_3_4_SERIES.named("230i", "430i") + B46_X1 + B46_X2).madeIn(2018..2019) +
        (B58_IN_2_3_4_SERIES + B58_7_SERIES).madeIn(2016..2019),
)

internal val PURGE_VALVE_BREAKS = BmwBulletin(
    number = "SI B13 04 20",
    nhtsaId = 10176363,
    cars = (
        B46_IN_2_3_4_SERIES + B46_530I + B46_X1 + B46_X2 + B58_IN_2_3_4_SERIES + B58_7_SERIES + B58_CARS.named("540i", "X5", "X7") + X3_AND_X4
        ).madeIn(2016..2019),
    codes = bmwCodes("118001", "118401", "191C02", "195014"),
    finding = "on B46, B48, and B58 cars built up to March 2019, the purge valve can break inside and click very loudly, and the fix " +
        "is a new valve",
)

internal val TANK_VENT_LINE = BmwBulletin(
    number = "SI B16 03 22",
    nhtsaId = 10227547,
    cars = X3_AND_X4_WITH_M_MODELS.madeIn(2018..2021),
    codes = bmwCodes("190F08", "191C02"),
    finding = "on X3 and X4 cars built up to March 10, 2021, a vent line inside the fuel tank can come loose, so raw fuel reaches the " +
        "charcoal canister and the leak detector",
)

internal val CRANKCASE_VALVE_WARRANTY = BmwBulletin(
    number = "SI B01 14 23",
    nhtsaId = 10245365,
    cars = FIRST_B58_CARS,
    codes = bmwCodes("140601", "140610"),
    finding = "the rubber diaphragm in the crankcase vent valve, built into the valve cover, can split, with blue or white smoke after " +
        "a cold start, a whistle at idle, and a cylinder 6 misfire, and BMW extended its warranty to 15 years or 150,000 miles on the " +
        "cars it lists by VIN",
)

private val LEAK_DETECTOR = BmwBulletin(
    number = "SI B16 04 17",
    nhtsaId = 10146755,
    cars = (B46_530I + B58_CARS.named("540i")).madeIn(2017..2017),
    codes = bmwCodes("194006", "190302"),
    finding = "on the 5 Series, the cause is a loose fuel cap, a leak in the fuel vapor system, or a failed leak detector (NVLD); BMW " +
        "extended the detector's warranty to 15 years or 150,000 miles on the 2017 530i cars it lists by VIN",
)

internal val RICH_IN_WINTER = BmwBulletin(
    number = "SI B11 07 17",
    nhtsaId = 10161546,
    cars = (FIRST_B46_B48 + (B46_B48_CARS.named("X2", "X3"))).madeIn(2016..2018),
    codes = bmwCodes("118002"),
    finding = "on B46 cars built up to July 15, 2018, cold starts and short winter trips leave fuel-heavy vapor in the engine, and the " +
        "engine computer's check was too sensitive; the fix is an oil change and new software, with no parts unless a real failure is found",
)

internal val VANOS_SOFTWARE = BmwBulletin(
    number = "SI B12 08 18",
    nhtsaId = 10136333,
    cars = (FIRST_B46_B48 + FIRST_B58 + B46_X2 + X3_AND_X4.named("X3")).madeIn(2016..2018),
    codes = bmwCodes(
        "130E20", "130F20", "130104", "130715", "130108", "130713", "130308", "130714", "130304", "130716", "13070B", "130709", "13070C",
        "13070A",
    ),
    finding = "on B46 and B58 cars built up to March 14, 2018, two versions of the engine computer's software set these cam " +
        "timing faults and make the engine run rough, and the fix is a software update",
)

private val VALVE_LIFT_SOFTWARE = BmwBulletin(
    number = "SI B12 13 18",
    nhtsaId = 10188938,
    cars = (B46_IN_2_3_4_SERIES + B46_530I + B58_IN_2_3_4_SERIES + B58_7_SERIES + B58_CARS.named("540i") + X3_AND_X4.named("X3")).madeIn(2016..2019),
    codes = bmwCodes("21A02D"),
    finding = "on early B46, B48, and B58 cars, a software error makes the engine run rough or hesitate from a stop; the fix is a " +
        "software update and a Valvetronic relearn, with no parts",
)

internal val WASTEGATE_HARNESS = BmwBulletin(
    number = "SI B12 28 16",
    nhtsaId = 10146784,
    cars = (B46_IN_2_3_4_SERIES + B58_IN_2_3_4_SERIES + B58_7_SERIES).madeIn(2016..2017),
    codes = bmwCodes("123411", "123412", "123401", "123437"),
    finding = "on B46, B48, and B58 cars built up to July 31, 2016, electrical noise in the engine sensor harness upsets the wastegate " +
        "position signal and cuts power, and the fix is a harness of a later version",
)

internal val WASTEGATE_CORROSION = BmwBulletin(
    number = "SI B11 04 24",
    nhtsaId = 11008988,
    cars = (M340I_BY_EITHER_NAME + B58_CARS.named("M440i")).madeIn(2020..2024) + B58_CARS.named("M240i").madeIn(2022..2024),
    codes = bmwCodes("123432", "123433", "123511"),
    finding = "on all-wheel-drive M340i, M440i, and M240i cars built before June 1, 2024, the turbo's wastegate lever can corrode and " +
        "bind; a binding lever means a new turbo and a better splash cover",
)

internal val HIGH_IDLE_AT_ALTITUDE = BmwBulletin(
    number = "SI B12 10 17",
    nhtsaId = 10149230,
    cars = FIRST_B46_B48.madeIn(2016..2017),
    codes = bmwCodes("1E0001"),
    finding = "on B46 cars built through June 30, 2017, a software error lets the warm idle climb to about 1200 rpm, mostly above 5,000 " +
        "feet, and the fix is a software update",
)

internal val FROZEN_THROTTLE = BmwBulletin(
    number = "SI B12 04 20",
    nhtsaId = 10172489,
    cars = B46_X2.madeIn(2019..2020) + (B46_X1 + B46_GRAN_COUPE).madeIn(2020..2020),
    codes = bmwCodes("10170C", "100213"),
    finding = "on the 2020 X1, X2, 228i, and M235i and the 2019 X2 M35i, built up to November 9, 2019 and parked at 23 degrees " +
        "Fahrenheit or colder, the throttle can freeze, so the engine cannot rev past about 1,200 rpm; the fix is a software update",
)

private val THROTTLE_ADAPTATION = BmwBulletin(
    number = "SI B12 31 16",
    nhtsaId = 10150963,
    cars = B58_CARS.named("340i", "740i", "740Li").madeIn(2016..2016),
    codes = bmwCodes("10170F"),
    finding = "on 340i and 7 Series cars built up to June 23, 2016, leaving the ignition on for more than 30 seconds before starting " +
        "can put the engine in limp mode; switching the ignition off and on clears it, and the fix is a software update",
)

internal val COLD_START_TIMING = BmwBulletin(
    number = "SI B12 21 17",
    nhtsaId = 10176362,
    cars = B46_X1.madeIn(2016..2019) + B46_X2.madeIn(2018..2019),
    codes = bmwCodes("151001"),
    finding = "on X1 and X2 cars with the B46, a software error makes the engine run rough right after a cold start, and it may stall " +
        "going into gear; the fix is a software update",
)

internal val CRANK_WHEEL_SOFTWARE = BmwBulletin(
    number = "SI B11 12 19",
    nhtsaId = 10171479,
    cars = (
        B46_X1 + B46_X2 + B46_GRAN_COUPE + B46_530I + X3_AND_X4 + B58_X5_TO_X7 + B58_7_SERIES + B58_CARS.named("540i", "840i") +
            G20_3_SERIES + (B46_B48_CARS + B58_CARS).named("Z4")
        ).madeIn(2019..2020),
    codes = bmwCodes("213A2B"),
    finding = "on 2019 and 2020 cars that left the factory with the July 2019 software or later, the check for this fault was too " +
        "strict; the car drives normally, and the fix is a software update",
)

internal val HYBRID_MISFIRE_SOFTWARE = BmwBulletin(
    number = "SI B12 10 21",
    nhtsaId = 10228426,
    cars = listOf(
        CarMatch("BMW", setOf("330e", "330e xDrive"), 2021..2022),
        CarMatch("BMW", setOf("530e", "530e xDrive"), 2019..2022),
        CarMatch("BMW", setOf("X3"), 2020..2022, fuel = Fuel.PlugInHybrid),
    ),
    codes = bmwCodes("140110", "140210", "140310", "140410"),
    finding = "on 330e, 530e, and X3 xDrive30e plug-in hybrids built from September 24, 2018 to August 30, 2022, the engine " +
        "computer's software can misjudge the mixture as too rich, which can lead to misfires, and BMW updates it for free",
)

internal val G60_G70_SOFTWARE = BmwBulletin(
    number = "SI B12 11 25",
    nhtsaId = 11025668,
    cars = B58_CARS.named("540i").madeIn(2024..2025) + B58_7_SERIES.madeIn(2023..2025),
    codes = bmwCodes(
        "034AA5", "034AA8", "033812", "033813", "033814", "033815", "033816", "033817", "033818", "033819",
    ),
    finding = "on the newest 5 and 7 Series, an engine computer software error sets these faults, and the fix is a software update",
)

internal val LOST_CRANK_SIGNAL = BmwBulletin(
    number = "SI B12 23 19",
    nhtsaId = 10163995,
    cars = B46_IN_2_3_4_SERIES.named("330i").madeIn(2017..2018) + B46_IN_2_3_4_SERIES.named("230i", "430i").madeIn(2017..2019) +
        B46_X1.madeIn(2016..2019) + B46_X2.madeIn(2018..2019) + listOf(
        CarMatch("BMW", setOf("228i", "228i xDrive", "428i", "428i xDrive", "M235i", "M235i xDrive", "435i", "435i xDrive"), 2014..2016),
        CarMatch("BMW", setOf("320i", "320i xDrive", "328i", "328i xDrive", "528i", "528i xDrive"), 2012..2017, liters = 2.0),
        CarMatch("BMW", setOf("335i", "335i xDrive", "535i", "535i xDrive"), 2012..2016),
        CarMatch("BMW", setOf("X3"), 2013..2017, fuel = Fuel.Gasoline),
        CarMatch("BMW", setOf("X4"), 2015..2018),
    ),
    codes = bmwCodes("160001", "160020", "11A002", "180001", "180101"),
    finding = "when the crankshaft sensor signal drops out while driving, the engine runs rough and fuel pressure falls, and that can " +
        "damage the catalytic converter afterwards; the crankshaft signal fault comes first; for a car built in May or June 2018, " +
        "ask a dealer about recall 18V-465, which replaces the sensor for free",
)

private val STARTER_BELT = BmwBulletin(
    number = "SI B12 07 21",
    nhtsaId = 10252038,
    cars = B58_X5_TO_X7.madeIn(2019..2024) + (M340I_BY_EITHER_NAME + B58_CARS.named("M440i", "540i")).madeIn(2020..2023),
    codes = bmwCodes("21B209"),
    finding = "on B58 cars with the 48-volt system, the belt to the starter generator slips and wears, with noise, a smell, or smoke; " +
        "the fix is a new belt after checking the tensioner and every pulley; on a 2021 car, a hot smell or smoke can also be a loose " +
        "48-volt battery connection, which can start a fire, so stop the car and ask a dealer about recall 20V-761, a free repair",
)

internal val THERMOSTAT_WIRING = BmwBulletin(
    number = "SI B11 18 16",
    nhtsaId = 10146810,
    cars = B46_X1.madeIn(2016..2017),
    codes = bmwCodes("1D2401", "1D2402", "1D2404"),
    finding = "on the X1, damaged thermostat wiring lets coolant into the harness and the engine can overheat; BMW replaces the " +
        "thermostat with its bracket and water pump, and checks for corrosion",
)

private val CHARGE_COOLING_GAS = BmwBulletin(
    number = "SI B17 02 20",
    nhtsaId = 10224198,
    cars = B58_X5_TO_X7.madeIn(2019..2020),
    codes = bmwCodes("20A201"),
    finding = "on X5, X6, and X7 cars with the B58 built up to August 26, 2019, the coolant in the charge air cooling circuit breaks " +
        "down and makes gas, so coolant is lost; the fix is to drain and refill that circuit twice; its tank can hold pressure even " +
        "on a cold engine, so open the cap slowly or leave it to a shop",
)

private val COOLANT_LINES_IN_COLD = BmwBulletin(
    number = "SI B17 03 20",
    nhtsaId = 10176366,
    cars = X3_AND_X4.madeIn(2018..2019) + B58_CARS.named("X5", "X7").madeIn(2019..2019),
    codes = bmwCodes("20A201", "20A209"),
    finding = "on X3, X4, X5, and X7 cars built up to March 31, 2019, the coolant line connectors can leak at 5 degrees Fahrenheit or " +
        "colder, and the fix is new coolant lines",
)

private val OIL_PRESSURE_WHEN_NEW = BmwBulletin(
    number = "SI B11 22 16",
    nhtsaId = 10146628,
    cars = (FIRST_B46_B48 + FIRST_B58).madeIn(2016..2017),
    codes = bmwCodes("1C2002", "1FB801"),
    finding = "this is a false alarm only on a car with fewer than 60 miles on it; on any other car, take it as real, stop the engine, " +
        "and check the oil",
)

private val OIL_PRESSURE_SOFTWARE = BmwBulletin(
    number = "SI B12 07 18",
    nhtsaId = 10138375,
    cars = (FIRST_B46_B48.named("230i", "330i", "430i", "530i") + FIRST_B58 + X3_AND_X4.named("X3")).madeIn(2016..2018),
    codes = bmwCodes("1C0102"),
    finding = "on B46 and B58 cars built up to June 30, 2018, a software error can set this fault with no warning on the dash, and it is " +
        "false only when no other oil pressure fault is stored",
)

private val PROCESSOR_SOFTWARE = BmwBulletin(
    number = "SI B12 27 17",
    nhtsaId = 10136715,
    cars = (FIRST_B46_B48.named("230i", "330i", "430i", "530i") + FIRST_B58).madeIn(2016..2018),
    codes = bmwCodes("10501D"),
    finding = "on early B46 and B58 cars, a software error sets this fault with no symptom and no light, so update the software before " +
        "anyone replaces the engine computer; if the fault comes back on newer software, have it tested",
)

private val AIR_FLAPS = BmwBulletin(
    number = "SI B51 12 19",
    nhtsaId = 11005449,
    cars = B58_X5_TO_X7 + B58_CARS.named("840i") + G20_3_SERIES + (B46_B48_CARS + B58_CARS).named("Z4"),
    codes = bmwCodes("138207", "21B043", "138206", "21B042"),
    finding = "stones, ice, or a failed motor can block the air flaps behind the grille; look for debris first, and then the fix is a " +
        "software update or a new flap; if 21B042 set below 45 degrees Fahrenheit, ice is likely, and BMW says to just clear it; on " +
        "X5, X6, X7, 330i, and M340i cars built through October 2021, bulletin SI B01 03 25 extends the lower flap's warranty to 15 " +
        "years or 150,000 miles on the cars it lists by VIN, so ask a dealer before you pay",
)

internal val BMW_B_SERIES_BULLETINS = PURGE_VALVE_WARRANTIES + listOf(
    FIRST_PURGE_VALVE_WARRANTY,
    PURGE_VALVE_BREAKS,
    TANK_VENT_LINE,
    CRANKCASE_VALVE_WARRANTY,
    LEAK_DETECTOR,
    RICH_IN_WINTER,
    VANOS_SOFTWARE,
    VALVE_LIFT_SOFTWARE,
    WASTEGATE_HARNESS,
    WASTEGATE_CORROSION,
    HIGH_IDLE_AT_ALTITUDE,
    FROZEN_THROTTLE,
    THROTTLE_ADAPTATION,
    COLD_START_TIMING,
    CRANK_WHEEL_SOFTWARE,
    HYBRID_MISFIRE_SOFTWARE,
    G60_G70_SOFTWARE,
    LOST_CRANK_SIGNAL,
    STARTER_BELT,
    THERMOSTAT_WIRING,
    CHARGE_COOLING_GAS,
    COOLANT_LINES_IN_COLD,
    OIL_PRESSURE_WHEN_NEW,
    OIL_PRESSURE_SOFTWARE,
    PROCESSOR_SOFTWARE,
    AIR_FLAPS,
)
