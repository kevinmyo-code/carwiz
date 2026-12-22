package app.otto.garage.playbook

private val ZC32S_WITH_THE_2021_EXTENSION = listOf(
    CarMatch("Suzuki", setOf("Swift Sport", "Swift Sport ZC32S", "ZC32S"), 2013..2016),
    CarMatch("Suzuki", setOf("Swift"), 2013..2016, liters = 1.6),
)

internal val SUZUKI_BULLETIN_VARIANTS = listOf(
    PlaybookVariant(
        ZC32S_WITH_THE_2021_EXTENSION,
        codes("P0841", "P0965"),
        "On the ZC32S Swift Sport with the CVT, Suzuki found that the control valve body wears inside and can no longer hold the right oil " +
            "pressure. Quick stabs at the gas pedal and long fast drives wear it sooner. P0841 can come with a shaking car or an uneven " +
            "engine speed. P0965 comes with weak acceleration after you set off. Suzuki's fix is a new control valve body, not a whole " +
            "CVT. In Japan, Suzuki made that repair free for ten years from the car's first registration, at any distance, on cars built " +
            "from October 2013 to October 2016. Most of those ten years have run out, so check the registration date with a dealer " +
            "before you pay. The page covers cars sold in Japan only.",
        Bulletin("Suzuki", "warranty extension of July 1, 2021", null),
    ),
)

internal val SUZUKI_OWNER_REPORTS = listOf(
    PlaybookVariant(
        ZC31S,
        codes("P0420"),
        "On the ZC31S Swift Sport, owners say P0420 is common and that a new catalytic converter is mostly not the answer. Test: look and " +
            "listen for an exhaust leak at the downpipe joints, then watch the rear oxygen sensor in live data. Fix: seal any leak, and " +
            "replace the rear sensor only if it reads wrong, because one owner fitted a new one and the code came back. Leave the " +
            "converter until last. Tell the shop this car has two converters, one in the exhaust header and one in the middle pipe. " +
            "If the exhaust rattles, ask a dealer about Japanese recall 1717. On cars built for Japan from August 2005 to July 2006 the " +
            "converter can come loose inside the pipe and break, and the new pipe is free.",
        OwnerReports(
            listOf(
                "https://www.sssoc.co.uk/forum/topic/catalytic-converter-and-o2-sensor-faults/",
                "https://www.sssoc.co.uk/forum/topic/p0420-cat-failure/",
                "https://www.mlit.go.jp/jidosha/recall/recall06/08/list/recall08-281_l.pdf",
            ),
        ),
    ),
    PlaybookVariant(
        ZC31S,
        codes("P0171"),
        "On the ZC31S Swift Sport, one owner in Japan traced P0171 to the mass air flow sensor. He paid for an oxygen sensor that " +
            "changed nothing, then cured the code by cleaning dirt out of the air flow sensor. A workshop cured a stumble near 3,000 rpm " +
            "with a new air flow sensor after cleaning did not help, on a car that had shown P0171 18 months before but not that day. " +
            "Test: check the intake pipe for a dent or a loose clamp, and clean the sensor with air flow sensor cleaner only. If the light " +
            "comes on as you brake, have the seal between the brake master cylinder and the brake booster checked too. Mechanics say that " +
            "it can let air in, but rarely, and nobody showed it on their own car. Fix: replace only the part that fails its check. The " +
            "oxygen sensor can fail too, but watch it in live data before you buy one.",
        OwnerReports(
            listOf(
                "https://minkara.carview.co.jp/userid/3466202/car/3305894/6985294/note.aspx",
                "https://www.team-mho.com/swift-airflow/",
                "https://www.team-mho.com/swift-p0171/",
                "https://minkara.carview.co.jp/userid/2287376/car/3738188/8250339/note.aspx",
                "https://carview.yahoo.co.jp/ncar/catalog/suzuki/swift_sport/chiebukuro/detail/?qid=10220156015",
            ),
        ),
    ),
    PlaybookVariant(
        ZC31S,
        codes("P0300", "P0301", "P0302", "P0303", "P0304"),
        "On the ZC31S Swift Sport, owners call the ignition coils a weak point, and one cured a rough idle by replacing a bad coil. The " +
            "car has two coils. One fires cylinders 1 and 4, the other fires 2 and 3, and each has a short lead to its second plug. " +
            "Test: swap the two coils. If the misfire moves to the other pair, that coil is bad. If it stays, check the leads and the " +
            "plugs. Look down the plug wells for oil, and check the oil level too. Fix: replace the bad coil, and the plugs as a set.",
        OwnerReports(
            listOf(
                "https://trinituner.com/v4/forums/viewtopic.php?p=7088968",
                "https://ameblo.jp/imae-motors/entry-12680081222.html",
            ),
        ),
    ),
)
