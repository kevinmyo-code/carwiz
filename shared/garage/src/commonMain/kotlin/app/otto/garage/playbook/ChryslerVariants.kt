package app.otto.garage.playbook

private val RAMS = setOf("Ram", "Ram 1500", "Ram 2500", "Ram 3500")

private fun minivans(years: IntRange, vararg liters: Double) = liters.flatMap { size ->
    listOf(
        CarMatch("Chrysler", setOf("Town & Country", "Town and Country", "Voyager"), years, size),
        CarMatch("Dodge", setOf("Caravan", "Grand Caravan", "Caravan/Grand Caravan"), years, size),
        CarMatch("Plymouth", setOf("Voyager", "Grand Voyager", "Voyager/Grand Voyager"), years, size),
    )
}

private val CHRYSLER_RECALLS = listOf(
    PlaybookVariant(
        listOf(2000, 2002).map { CarMatch("Jeep", setOf("Grand Cherokee"), it..it) },
        codes("P1491"),
        "Keep the hood shut while the engine runs until you know if this Grand Cherokee's fan was replaced. Safety recall 06V-199 " +
            "covers some 2000 and 2002 ones: the electric cooling fan's plastic blades can break off, and with the hood open they can " +
            "hit someone. A Jeep dealer checks the VIN and fits a new fan for free, so ask before you buy a relay or a fan.",
        Bulletin("Chrysler", "Safety Recall F25", null),
    ),
    PlaybookVariant(
        listOf(CarMatch("Jeep", setOf("Grand Cherokee"), 2004..2004, liters = 4.0)),
        codes("P0320", "P1391"),
        "On some 2004 Grand Cherokees with the 4.0, the insulation on the crankshaft sensor's wires cracks. Water then gets in, and the " +
            "engine can stall on the road. Safety recall 04V-112 covers it, and a Jeep dealer replaces the sensor for free. Give the " +
            "dealer the VIN before you buy a sensor.",
        Bulletin("Chrysler", "Safety Recall D13", null),
    ),
    PlaybookVariant(
        listOf(CarMatch("Chrysler", setOf("Sebring"), 2001..2001), CarMatch("Dodge", setOf("Stratus"), 2001..2001)),
        codes("P0320", "P0335", "P1391"),
        "On some 2001 Sebring and Stratus cars built from April to July 2000, most likely the coupes, the crankshaft sensor's wires can " +
            "rub on a heat shield until they short, and the engine can die on the road. Safety recall 00V-299 covers it, and a dealer " +
            "moves the wires for free. Give the dealer the VIN, and look for a rubbed wire near the shield before you buy a sensor.",
        Bulletin("Chrysler", "Safety Recall 00V-299", null),
    ),
    PlaybookVariant(
        listOf(CarMatch("Dodge", setOf("Durango"), 1998..1998)),
        codes("P1682"),
        "On some 1998 Durangos the alternator's cable was not tight where it bolts to the power distribution center, the fuse and relay " +
            "box under the hood. A loose cable there arcs and can start a fire. Safety recall 98V-019 covers it, and a dealer tightens " +
            "the cables for free. If that spot looks burnt or melted, don't drive it.",
        Bulletin("Chrysler", "Safety Recall 98V-019", null),
    ),
    PlaybookVariant(
        listOf(CarMatch("Dodge", RAMS, 2001..2001)),
        codes("P1682"),
        "On some 2001 Rams the alternator's wire can work loose where it bolts to the power distribution center, the fuse and relay box " +
            "under the hood, and that can start a fire. Safety recall 02V-042 covers it, and a dealer checks and tightens it for " +
            "free. If that spot looks burnt or melted, don't drive it.",
        Bulletin("Chrysler", "Safety Recall B04", null),
    ),
)

private val CHRYSLER_BULLETINS = listOf(
    PlaybookVariant(
        minivans(1998..1998, 2.4, 3.3, 3.8),
        codes("P1491"),
        "On some 1998 minivans with the 2.4, 3.3 or 3.8, Chrysler found that the radiator fan relay may not turn the fans on, so the engine " +
            "can overheat. The fix was a new relay together with new engine computer software, and Chrysler did it for free at the " +
            "time. Watch the temperature gauge, and ask a dealer if this van had both parts done before you replace only the relay.",
        Bulletin("Chrysler", "Customer Satisfaction Notification 771", null),
    ),
    PlaybookVariant(
        minivans(2001..2003, 3.3, 3.8),
        codes("P1594"),
        "On 2001-2003 minivans with the 3.3 or 3.8, Chrysler found that this code and the battery light can come on when nothing is wrong. " +
            "The code can also be real, so have the charging voltage measured with the engine running first. If the voltage is " +
            "normal, new engine computer software from a dealer fixes it, not an alternator.",
        Bulletin("Chrysler", "18-023-03", null),
    ),
    PlaybookVariant(
        listOf(CarMatch("Chrysler", setOf("PT Cruiser"), 2001..2001)),
        codes("P0645", "P1282", "P1489", "P1490", "P1495"),
        "On a 2001 PT Cruiser automatic built before April 26, 2000, turning the key off while still in gear with your foot on the brake sets " +
            "this code when nothing is wrong. The light comes on at the next start, and the car drives normally. Clear it, shift to " +
            "Park before you turn the key off, and see if it stays away. Chrysler's fix is a diode added to the transmission " +
            "computer's plug. The build date is on the label in the driver's door frame.",
        Bulletin("Chrysler", "18-07-00", null),
    ),
    PlaybookVariant(
        listOf(CarMatch("Dodge", setOf("Viper"), 2004..2004), CarMatch("Dodge", RAMS + "Ram SRT-10", 2004..2004, liters = 8.3)),
        codes("P0320", "P1494"),
        "On the 2004 Viper and Ram SRT-10, Chrysler found that this code can be false. If the engine starts and runs normally, ask a dealer " +
            "for the engine computer software update before you buy a crank sensor or a leak detection pump.",
        Bulletin("Chrysler", "18-004-05", null),
    ),
)

internal val CHRYSLER_VARIANTS: List<PlaybookVariant> = CHRYSLER_RECALLS + CHRYSLER_BULLETINS
