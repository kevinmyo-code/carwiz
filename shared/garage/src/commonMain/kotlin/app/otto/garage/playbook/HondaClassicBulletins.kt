package app.otto.garage.playbook

internal val HONDA_CLASSIC_BULLETINS = listOf(
    PlaybookVariant(
        listOf(civicCar(1996..1999, 1.6), hondaCar("CR-V", 1997..1999)),
        codes("P0715", "P0730"),
        "On 1996-1999 Civics and 1997-1999 CR-Vs with an automatic, except the Civic HX, Honda traced these codes to dirt in the linear solenoid or " +
            "a broken spring inside the transmission. The shifts turn harsh, or the car stays in first gear. Fix: Honda flushes the transmission " +
            "with its own fluid and replaces the linear solenoid. It replaces the transmission only if that does not help.",
        Bulletin("Honda", "00-012", null),
    ),
    PlaybookVariant(
        listOf(civicCar(1998..2000, 1.6)),
        codes("P0740"),
        "On a 1998-2000 Civic EX whose automatic transmission was replaced, Honda found P0740 can mean the shop fitted the DX or LX unit, which " +
            "has a different speed sensor gear. Ask which unit went in before you pay for more transmission work.",
        Bulletin("Honda", null, 10009028),
    ),
)
