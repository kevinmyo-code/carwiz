package app.otto.garage.playbook

private val CIVICS = setOf("Civic", "Civic Si", "Civic SiR")
private val DEL_SOLS = setOf("del Sol", "Civic del Sol")
private val TYPE_RS = setOf("Civic Type R", "Civic", "Type R")

private fun bmw(codes: Set<String>, models: Set<String>, years: IntRange) =
    ChassisCode("BMW", codes, models + models.map { "$it xDrive" }, years)

private fun honda(codes: Set<String>, models: Set<String>, years: IntRange, means: String? = null) = ChassisCode("Honda", codes, models, years, means)

private fun acura(codes: Set<String>, model: String, years: IntRange) = ChassisCode("Acura", codes, setOf(model), years)

private fun mitsubishi(codes: Set<String>, models: Set<String>, years: IntRange, means: String? = null) =
    ChassisCode(MITSUBISHI, codes, models, years, means)

private fun miata(codes: Set<String>, years: IntRange) = ChassisCode("Mazda", codes, MIATA_NAMES, years)

private fun nissan(codes: Set<String>, models: Set<String>, years: IntRange) = ChassisCode("Nissan", codes, models, years)

private fun swiftSport(code: String, years: IntRange) = ChassisCode("Suzuki", setOf(code), setOf("Swift Sport", "Swift"), years, means = "Swift Sport")

private fun jeep(code: String, models: Set<String>, years: IntRange, means: String? = null) = ChassisCode("Jeep", setOf(code), models, years, means)

private val bmwCodes = listOf(
    bmw(setOf("E36"), setOf("318i", "318iS", "318iC", "325i", "325iS", "325iC", "328i"), 1992..1998),
    bmw(setOf("E36"), setOf("318ti", "323iS", "323iC", "328iS", "328iC", "M3"), 1992..1999),
    bmw(setOf("E46"), setOf("323i", "323Ci", "325i", "325xi", "328i", "328Ci", "330i", "330xi", "3 Series"), 1999..2005),
    bmw(setOf("E46"), setOf("325Ci", "330Ci", "M3", "M3Ci"), 2000..2006),
    bmw(setOf("E90", "E91"), setOf("325i", "325xi", "330i", "330xi"), 2006..2006),
    bmw(setOf("E90", "E91", "E92", "E93"), setOf("328i", "328xi", "335i", "335xi"), 2007..2011),
    bmw(setOf("F30", "F31"), setOf("320i", "328i", "330i", "330e", "340i"), 2012..2018),
    bmw(setOf("G20"), setOf("330i", "330e", "M340i"), 2019..LATEST),
    bmw(setOf("F22", "F23"), setOf("228i", "M235i"), 2014..2016),
    bmw(setOf("F22", "F23"), setOf("230i", "M240i"), 2017..2021),
    bmw(setOf("G42"), setOf("230i", "M240i"), 2022..LATEST),
    bmw(setOf("F44"), setOf("228i", "M235i"), 2020..2024),
    bmw(setOf("F32", "F33", "F36"), setOf("428i", "430i", "435i", "440i"), 2014..2020),
    bmw(setOf("G22", "G23", "G26"), setOf("430i", "M440i"), 2021..LATEST),
    bmw(setOf("G30"), setOf("530i", "530e", "540i"), 2017..2023),
    bmw(setOf("G11", "G12"), setOf("740i", "740Li", "740e"), 2016..2022),
    bmw(setOf("F48"), setOf("X1"), 2016..2022),
    bmw(setOf("F39"), setOf("X2"), 2018..2023),
    bmw(setOf("G01"), setOf("X3"), 2018..2024),
    bmw(setOf("G02"), setOf("X4"), 2019..2025),
    bmw(setOf("G05"), setOf("X5"), 2019..LATEST),
    bmw(setOf("G06"), setOf("X6"), 2020..LATEST),
    bmw(setOf("G07"), setOf("X7"), 2019..LATEST),
    bmw(setOf("G29"), setOf("Z4"), 2019..LATEST),
    ChassisCode("Toyota", setOf("A90", "A91", "J29"), setOf("Supra", "GR Supra"), 2020..LATEST),
)

private val hondaCodes = listOf(
    honda(setOf("EG6"), CIVICS, 1992..1995, means = "Civic"),
    honda(setOf("EG", "EG3", "EG4", "EG5", "EG8", "EG9", "EH2", "EH3", "EJ1"), CIVICS, 1992..1995),
    honda(setOf("EG1", "EG2", "EH6"), DEL_SOLS, 1993..1997),
    honda(setOf("EK", "EK3", "EK4", "EJ6", "EJ7", "EJ8", "EM1"), CIVICS, 1996..2000),
    honda(setOf("EK9"), TYPE_RS, 1997..2000, means = "Civic Type R"),
    honda(setOf("EP3"), CIVICS + "Civic Type R", 2001..2005),
    honda(setOf("FA5", "FD2", "FG2"), CIVICS + "Civic Type R", 2006..2011),
    honda(setOf("FB6", "FG4"), CIVICS, 2012..2015),
    honda(setOf("FK8"), TYPE_RS, 2017..2021, means = "Civic Type R"),
    honda(setOf("FL5"), TYPE_RS, 2023..LATEST, means = "Civic Type R"),
    honda(setOf("AP1"), setOf("S2000"), 2000..2003),
    honda(setOf("AP2"), setOf("S2000"), 2004..2009),
    acura(setOf("DC2", "DC4", "DB7", "DB8"), "Integra", 1994..2001),
    acura(setOf("DC5"), "RSX", 2002..2006),
    acura(setOf("CL9"), "TSX", 2004..2008),
    acura(setOf("CU2"), "TSX", 2009..2014),
)

private val mitsubishiCodes = listOf(
    mitsubishi(setOf("CK", "CK1", "CK2", "CK4", "CK5", "CM", "CM2", "CM5", "CK1A", "CK2A", "CK4A", "CM2A", "CM5A"), setOf("Lancer"), 1996..2001),
    mitsubishi(setOf("CT9A"), EVO_8_AND_9_NAMES + "Lancer", 2003..2006, means = "Lancer Evolution"),
    mitsubishi(setOf("CZ4A"), EVO_X_NAMES + "Lancer", 2008..2015, means = "Lancer Evolution"),
    mitsubishi(setOf("CW"), setOf("Outlander"), 2007..2013),
    mitsubishi(setOf("GF"), setOf("Outlander"), 2014..2020),
)

internal val chassisCodes: List<ChassisCode> = bmwCodes + hondaCodes + mitsubishiCodes + listOf(
    miata(setOf("NA", "NA6", "NA8"), 1990..1997),
    miata(setOf("NB"), 1999..2005),
    miata(setOf("NC"), 2006..2015),
    miata(setOf("ND"), 2016..LATEST),
    nissan(setOf("S13", "HS13", "RPS13", "PS13"), setOf("240SX", "200SX"), 1989..1994),
    nissan(setOf("S13", "PS13"), setOf("Silvia"), 1988..1993),
    nissan(setOf("S13", "RS13", "RPS13"), setOf("180SX"), 1989..1998),
    nissan(setOf("S14"), setOf("240SX"), 1995..1998),
    swiftSport("ZC31S", 2005..2011),
    swiftSport("ZC32S", 2012..2017),
    swiftSport("ZC33S", 2017..2025),
    jeep("XJ", setOf("Cherokee"), 1987..2001, means = "Cherokee"),
    jeep("WJ", setOf("Grand Cherokee"), 1999..2004),
    jeep("WK2", setOf("Grand Cherokee"), 2011..2021),
    jeep("TJ", setOf("Wrangler"), 1997..2006),
    jeep("JK", setOf("Wrangler", "Wrangler Unlimited"), 2007..2018),
)
