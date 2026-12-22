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
        "On the ZC31S Swift Sport, owners say P0420 is common and that a new catalytic converter is mostly not the answer. Test: look and " +
            "listen for an exhaust leak at the downpipe joints, then watch the rear oxygen sensor in live data. Fix: seal any leak, and " +
            "replace the rear sensor only if it reads wrong, because one owner fitted a new one and the code came back. Leave the " +
            "converter until last. Tell the shop this car has two converters, one in the exhaust header and one in the middle pipe.",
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
        "On the ZC31S Swift Sport, owners call the ignition coils a weak point, and one cured a rough idle by replacing a bad coil. The " +
            "car has two coils. One fires cylinders 1 and 4, the other fires 2 and 3, and each has a short lead to its second plug. " +
            "Test: swap the two coils. If the misfire moves to the other pair, that coil is bad. If it stays, check the leads and the " +
            "plugs. Check the oil level too. Fix: replace the bad coil, and the plugs as a set.",
        OwnerReports(listOf("https://trinituner.com/v4/forums/viewtopic.php?p=7088968")),
    ),
)
