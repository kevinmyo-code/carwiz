package app.otto.garage.playbook

private val SPORT_NAMES = setOf("Swift Sport", "Swift Sport ZC31S", "ZC31S")

private val ZC31S = listOf(
    CarMatch("Suzuki", SPORT_NAMES, 2005..2011),
    CarMatch("Suzuki", setOf("Swift"), 2005..2011, liters = 1.6),
)

internal val SUZUKI_OWNER_REPORTS = listOf(
    PlaybookVariant(
        ZC31S,
        codes("P0420"),
        "On the ZC31S Swift Sport, owners say P0420 is common and that a new catalytic converter is mostly not the answer. One traced it to " +
            "the rear oxygen sensor. Test: look and listen for an exhaust leak at the downpipe joints, then watch the rear oxygen " +
            "sensor in live data. Fix: seal any leak, then the rear sensor, and leave the converter until last. Tell the shop this " +
            "car has two converters, one in the exhaust header and one in the middle pipe.",
        OwnerReports(
            listOf(
                "https://www.sssoc.co.uk/forum/topic/catalytic-converter-and-o2-sensor-faults/",
                "https://www.sssoc.co.uk/forum/topic/p0420-cat-failure/",
            ),
        ),
    ),
    PlaybookVariant(
        ZC31S,
        codes("P0300", "P0301", "P0302", "P0303", "P0304"),
        "On the ZC31S Swift Sport, owners call the ignition coils a weak point, and one cured a rough idle and misfire with new coils and " +
            "plugs and a throttle body clean. Test: swap the coil from the misfiring cylinder with another one and see if the " +
            "misfire moves with it. Check the oil level too. Fix: replace the bad coil, and the plugs as a set.",
        OwnerReports(listOf("https://trinituner.com/v4/forums/viewtopic.php?p=7088968")),
    ),
)
