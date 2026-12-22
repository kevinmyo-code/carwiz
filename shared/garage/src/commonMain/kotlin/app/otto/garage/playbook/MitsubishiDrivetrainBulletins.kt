package app.otto.garage.playbook

internal val MITSUBISHI_DRIVETRAIN_BULLETINS = listOf(
    PlaybookVariant(
        listOf(evoX(2008..2015)) + ralliart(2009..2015),
        codes(
            "P0630", "P0701", "P0702", "P0712", "P0713", "P0715", "P0716", "P0717", "P0725", "P0746", "P0753", "P0758", "P0776",
            "P0842", "P0843", "P0847", "P0848", "P0960", "P0961", "P0962", "P0963", "P0964", "P0965", "P0966", "P0967", "P0968",
            "P0970", "P0971", "P0973", "P0974", "P0976", "P0977", "P1637", "P1676", "P1802", "P1804", "P1805", "P1806", "P1807",
            "P1808", "P180C", "P181C", "P181F", "P1852", "P1855", "P1862", "P1863", "P1864", "P1866", "P1867", "P1868", "P186A",
            "P186B", "P186C", "P186D", "P186E", "P186F", "P1870", "P1871", "P1872", "P1880", "P1881", "P2718", "P2719", "P2720",
            "P2721", "P2727", "P2728", "P2729", "P2730", "P2733", "P2736", "P2738", "P2739", "P2742", "P2743", "P2809", "P2812",
            "P2814", "P2815",
        ),
        "On the twin-clutch SST, Mitsubishi lists this as a code for the mechatronic, the valve body and computer in one unit. First " +
            "check the fluid, the battery above 12.4 volts, and the transmission connector, and unplug aftermarket devices. Then clear " +
            "the code and drive. If it comes back, the mechatronic is replaced, then programmed and taught, not the whole " +
            "transmission. If \"slow down\" shows, the fluid is above 250 °F: stop and let it cool, since above 260 °F the car opens " +
            "its clutches and you lose drive.",
        Bulletin("Mitsubishi", "TSB-16-22-003", 10091782),
    ),
    PlaybookVariant(
        listOf(evoX(2008..2013)) + ralliart(2009..2013),
        codes("P0841", "P0846"),
        "On the twin-clutch SST, Mitsubishi ties these codes to the clutch pack. The dealer clears the code and road tests the car " +
            "twice. If it comes back after the second drive, the clutch assembly is replaced and the transmission is taught again.",
        Bulletin("Mitsubishi", "TSB-13-22-002", 10172209),
    ),
    PlaybookVariant(
        listOf(evoX(2008..2015)) + ralliart(2009..2015),
        codes("C161E"),
        "Mitsubishi found road salt corrodes the all-wheel control hydraulic pump unit on the Evo X and Ralliart. If the pump code is " +
            "stored and no pipe leaks, the unit is replaced: part 3520A045 with active yaw control, or 3520A046 for the Ralliart and " +
            "the Evo RS. Mitsubishi says the car is safe to drive meanwhile, without its active differentials. The 10 year or " +
            "100,000 mile extended warranty has mostly run out by age.",
        Bulletin("Mitsubishi", "TSB-14-22-005", 10057510),
    ),
    PlaybookVariant(
        listOf(evoX(2008..2011)) + ralliart(2009..2011),
        codes("C161E"),
        "On 2008-2011 Evos and 2009-2011 Ralliarts built before October 31, 2010, Mitsubishi found the all-wheel control computer can set " +
            "this code with a good pump in extreme cold, near -22 °F. If it came on in that kind of cold, ask a dealer about the software " +
            "update before anyone replaces the pump.",
        Bulletin("Mitsubishi", "TSB-11-22-002", null),
    ),
    PlaybookVariant(
        listOf(
            lancer(2016..2017),
            outlander(2016..2020, liters = 2.4),
            outlander(2022..2024, liters = 2.5),
            outlanderSport(2015..2017, liters = 2.0),
            outlanderSport(2018..2024),
        ),
        codes("P0776", "P0730", "P0741", "P084A", "P0969", "P2719"),
        "On these cars with the CVT-8, Mitsubishi traced a shudder or surge to slow hydraulic pressure. The belt then slips and puts " +
            "metal powder in the fluid. The powertrain warranty covers it for 10 years or 100,000 miles for the first owner, and 5 years or " +
            "60,000 miles for later owners. Ask a dealer to check that recall SR-16-006 was done on a 2015-2016 car. For P0776 and P084A " +
            "they also inspect the belt with a borescope. With a good belt, the valve body alone is replaced. With slip marks, the belt, " +
            "pulleys, and valve body are. A whole new transmission needs Mitsubishi's own approval, so ask why before you accept one. Until " +
            "it is fixed, drive gently, since each slip wears the belt.",
        Bulletin("Mitsubishi", "TSB-20-23-001REV4", 10252691),
    ),
    PlaybookVariant(
        listOf(outlanderSport(2015..2017)),
        codes("P1740"),
        "On 2015-2017 Outlander Sports that bang going from neutral into drive or reverse, Mitsubishi traced P1740 to how the CVT " +
            "computer watches its solenoid voltage. The fix is a revised CVT computer, not a transmission.",
        Bulletin("Mitsubishi", "TSB-20-23C-001", 10182328),
    ),
    PlaybookVariant(
        listOf(outlander(2022..2023)),
        codes("P0780", "P0706"),
        "On 2022-2023 Outlanders, Mitsubishi found a brief bad contact in the gear position switch can drop the CVT into neutral, so " +
            "the car will not drive. A dealer updates the software. If it happens on the road, coast to a safe place and have the car " +
            "towed.",
        Bulletin("Mitsubishi", "TSB-23-23-002", 10234022),
    ),
    PlaybookVariant(
        listOf(outlander(2022..2022)),
        codes("P0780"),
        "On the 2022 Outlander, Mitsubishi says the shift actuator, 2615A043, and the gear position switch, 8617B127, are sold on " +
            "their own. If one of them has failed, the transmission does not have to be replaced.",
        Bulletin("Mitsubishi", "TIN-21-23-001", 10204203),
    ),
    PlaybookVariant(
        listOf(outlander(2007..2007)),
        codes("P0712", "P0713"),
        "On 2007 Outlanders without the 2007 transmission software update, Mitsubishi found these two codes are swapped: P0712 then means " +
            "an open circuit at the fluid temperature sensor, and P0713 a short. Ask a dealer whether the update was done before you test " +
            "or buy a sensor.",
        Bulletin("Mitsubishi", "TSB-07-23-006", 10022412),
    ),
    PlaybookVariant(
        listOf(outlander(2014..2018)),
        codes("U0431"),
        "On 2014-2018 all-wheel-drive Outlanders built before March 2018, Mitsubishi found the all-wheel-drive computer can set this " +
            "code and the 4WD warning by mistake. A dealer updates that computer.",
        Bulletin("Mitsubishi", "TSB-18-23-001", 10142737),
    ),
    PlaybookVariant(
        listOf(outlander(2017..2017, liters = 3.0)),
        codes("P0317"),
        "On 2017 Outlander V6s built up to early September 2016, Mitsubishi found the transmission computer stores P0317 by mistake. It " +
            "really means the computer lost contact with the electric parking brake. A dealer updates the transmission computer.",
        Bulletin("Mitsubishi", "TSB-17-23-001", 10098938),
    ),
)
