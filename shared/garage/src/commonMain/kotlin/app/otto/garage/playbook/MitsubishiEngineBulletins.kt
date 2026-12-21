package app.otto.garage.playbook

internal val MITSUBISHI_ENGINE_BULLETINS = listOf(
    PlaybookVariant(
        listOf(evoX(2008..2011)) + ralliart(2009..2011),
        codes("P0012"),
        "On 2008-2011 Evos and 2009-2011 Ralliarts built before January 27, 2011, Mitsubishi found the engine computer's limit was " +
            "wrong, so P0012 and \"engine system service required\" could show with a chain that was still good. A dealer updates the " +
            "software, looks at the chain for stretch, and resets the learned value. If the chain has stretched, the timing chain and " +
            "the oil pump chain are both replaced. Have the variable valve timing oil valves checked for debris too.",
        Bulletin("Mitsubishi", "TSB-12-13-006", 10170691),
    ),
    PlaybookVariant(
        listOf(
            evoX(2010..2011),
            lancerAndSportback(2010..2011),
            outlander(2010..2011, liters = 2.4),
            outlanderSport(2011..2011),
        ) + ralliart(2010..2011),
        codes("P0016", "P0017"),
        "On four-cylinder 2010-2011 Mitsubishis built before January 27, 2011, Mitsubishi found a wrong software setting can set these " +
            "codes by mistake. A dealer updates the engine computer, but first checks the variable valve timing oil valves for debris " +
            "and that the chain has not moved on its sprocket. On turbo cars the chain is also checked for stretch.",
        Bulletin("Mitsubishi", "TSB-11-13-008REVII", 10039588),
    ),
    PlaybookVariant(
        listOf(evoX(2008..2010)),
        codes("P1235"),
        EVO_COLD_BOOST_FINDING,
        Bulletin("Mitsubishi", "TSB-13-13-009", 10173900),
    ),
    PlaybookVariant(
        listOf(evoX(2011..2014)),
        codes("P0068"),
        EVO_COLD_BOOST_FINDING,
        Bulletin("Mitsubishi", "TSB-13-13-009", 10173900),
    ),
    PlaybookVariant(
        listOf(evoX(2008..2010)) + ralliart(2009..2010),
        codes("P1241"),
        TORQUE_LIMIT_FINDING,
        Bulletin("Mitsubishi", "SC-13-004", 10174064),
    ),
    PlaybookVariant(
        listOf(evoX(2011..2014)) + ralliart(2011..2014),
        codes("P061A"),
        TORQUE_LIMIT_FINDING,
        Bulletin("Mitsubishi", "SC-13-004", 10174064),
    ),
    PlaybookVariant(
        listOf(outlander(2007..2010), lancer(2008..2010), mitsubishi("Lancer Sportback", 2009..2010, liters = 2.4)),
        codes("P1235", "P1241"),
        SNOW_IN_AIR_CLEANER_FINDING,
        Bulletin("Mitsubishi", "TSB-13-13-008", 10054444),
    ),
    PlaybookVariant(
        listOf(
            outlander(2011..2013),
            outlanderSport(2011..2012),
            lancerAndSportback(2011..2012, liters = 2.0),
            lancerAndSportback(2011..2015, liters = 2.4),
        ),
        codes("P061A", "P0068"),
        SNOW_IN_AIR_CLEANER_FINDING,
        Bulletin("Mitsubishi", "TSB-13-13-008", 10054444),
    ),
    PlaybookVariant(
        listOf(outlanderSport(2014..2014, liters = 2.0)),
        codes("P061A", "P0068"),
        "On 2014 Outlander Sports with the 2.0L built before mid June 2014, Mitsubishi found frost can form on the airflow sensor " +
            "after driving in snow below freezing, and set these codes. A dealer updates the engine computer.",
        Bulletin("Mitsubishi", "TSB-14-13-001", 10056331),
    ),
    PlaybookVariant(
        listOf(
            lancerAndSportback(2011..2014, liters = 2.0),
            lancerAndSportback(2011..2014, liters = 2.4),
            outlander(2011..2013, liters = 2.4),
            outlanderSport(2011..2014, liters = 2.0),
        ),
        codes("P2097"),
        "On these non-turbo four-cylinders built before the end of May 2014, Mitsubishi found P2097 can come on falsely when the gas " +
            "pedal is pressed and let go suddenly. A dealer updates the engine computer. On 2011-2013 cars the dealer also replaces " +
            "the front air-fuel sensor.",
        Bulletin("Mitsubishi", "TSB-15-13-002", 10098762),
    ),
    PlaybookVariant(
        listOf(outlander(2014..2014, liters = 3.0)),
        codes("P2096", "P2097"),
        "On 2014 Outlander V6s built before July 9, 2013, Mitsubishi found the software's limit was too tight. The dealer first looks " +
            "for a real fault, and updates the engine computer if nothing is found.",
        Bulletin("Mitsubishi", "TSB-13-13-007", 10053648),
    ),
    PlaybookVariant(
        listOf(outlander(2010..2012, liters = 3.0)),
        codes("P2100"),
        "On 2010-2012 Outlander V6s, Mitsubishi found moisture in leftover exhaust gas can freeze the throttle plate at about 23 °F " +
            "(-5 °C), with a hard start or this code. If the car was parked below freezing and nothing else is wrong, a dealer " +
            "updates the engine computer.",
        Bulletin("Mitsubishi", "TSB-13-13-005REV", 10052273),
    ),
    PlaybookVariant(
        listOf(outlanderSport(2011..2011, liters = 2.0), lancerAndSportback(2011..2011, liters = 2.0)),
        codes("P0145"),
        "On 2011 cars with the 2.0L and California emissions equipment, Mitsubishi found P0145 for the third oxygen sensor can come on " +
            "falsely. A dealer updates the engine computer.",
        Bulletin("Mitsubishi", "TSB-13-13-002REV", 10172187),
    ),
    PlaybookVariant(
        listOf(
            outlander(2014..2018),
            outlanderSport(2013..2018),
            mitsubishi("Mirage", 2014..2017),
            mitsubishi("Mirage G4", 2017..2018),
        ),
        codes("P0657"),
        "If P0657 showed up in extreme cold and the engine did not answer the gas pedal at start, Mitsubishi says to replace only the " +
            "throttle control relay, part 8627A049. Nothing else needs to be replaced.",
        Bulletin("Mitsubishi", "TIN-18-13-001", 10133197),
    ),
    PlaybookVariant(
        listOf(
            evoX(2008..2015),
            lancer(2008..2017),
            mitsubishi("Lancer Sportback", 2010..2014),
            outlander(2007..2019),
            outlanderSport(2011..2019),
        ),
        codes("U0100", "U0101", "P0657"),
        "In extreme cold, Mitsubishi found relays under the hood can freeze, so the car will not restart, will not rev, or will not " +
            "pull away. It applies when these codes come with other lost-contact codes right after a very cold night. The fix is a " +
            "set of revised relays: 8627A050 for the main relay, and 8627A049 for the throttle, transmission, injector, and starter " +
            "relays.",
        Bulletin("Mitsubishi", "TSB-18-13-003", 10152871),
    ),
    PlaybookVariant(
        listOf(
            outlanderSport(2019..2022),
            outlander(2019..2020, liters = 2.4),
            mitsubishi("Outlander PHEV", 2021..2022),
            mitsubishi("Eclipse Cross", 2019..2022),
        ),
        codes("P0300", "P0301", "P0302", "P0303", "P0304"),
        "On these cars Mitsubishi traced misfires and sudden loss of power to a poor contact inside the ignition coil terminal. The " +
            "fix is to replace all the coils, not just one, with the revised ones made from November 2021 on. The lot code on the " +
            "coil shows its date.",
        Bulletin("Mitsubishi", "TSB-22-16-001REV2", 10246268),
    ),
    PlaybookVariant(
        listOf(outlander(2022..2024)),
        codes("P0401", "P0404"),
        "On 2022-2024 Outlanders, Mitsubishi says to update the engine computer first for these exhaust gas recirculation codes, and " +
            "to look for a bad part only if the codes come back.",
        Bulletin("Mitsubishi", "TSB-22-13-001REV", 11013874),
    ),
    PlaybookVariant(
        listOf(outlanderSport(2019..2019)),
        codes("P0401"),
        OUTLANDER_SPORT_EGR_FINDING,
        Bulletin("Mitsubishi", "TSB-23-13-004", 10241921),
    ),
    PlaybookVariant(
        listOf(outlanderSport(2020..2023)),
        codes("P0400"),
        OUTLANDER_SPORT_EGR_FINDING,
        Bulletin("Mitsubishi", "TSB-23-13-004", 10241921),
    ),
    PlaybookVariant(
        listOf(outlander(2022..2023)),
        codes("P0544", "P0545", "P0546", "P2081", "P159F"),
        "On 2022-2023 all-wheel-drive Outlanders, Mitsubishi found the exhaust temperature sensor's wire can break under heavy load, " +
            "which sets these codes. The campaign fix is new engine computer software. Mitsubishi says the sensor does not need to " +
            "be replaced.",
        Bulletin("Mitsubishi", "SC-23-001", 10238884),
    ),
    PlaybookVariant(
        listOf(outlander(2026..2026)),
        codes("P0128", "P2096", "P050A"),
        "On 2026 Outlanders, Mitsubishi traced these codes to faulty engine computer software and runs a service campaign to " +
            "update it. Ask a dealer whether this car is in the campaign before anyone replaces a part. Driver assistance " +
            "features may be off while the light is on.",
        Bulletin("Mitsubishi", "SC-26-003", 11037166),
    ),
    PlaybookVariant(
        listOf(CarMatch("Mitsubishi", setOf("Lancer Evolution", "Lancer Evolution IX", "Evolution IX", "Evo IX", "Evo 9", "Evo"), 2006..2006)),
        codes("P0420"),
        "On the 2006 Evo, Mitsubishi found that holding the engine past redline again and again overheats the catalytic converter. The " +
            "campaign updated the engine computer and replaced the converter if needed. Its extra warranty has ended.",
        Bulletin("Mitsubishi", "SC-13-002", 10173218),
    ),
    PlaybookVariant(
        listOf(lancer(2002..2007)),
        codes("P0340", "P0335"),
        "On 2002-2007 Lancers that are hard to start with these codes, Mitsubishi says the cause can be abnormal wear at the camshaft " +
            "position sensor. Have that sensor checked for wear first.",
        Bulletin("Mitsubishi", "0711001", 10021291),
    ),
    PlaybookVariant(
        listOf(lancer(2005..2006), outlander(2005..2006)),
        codes("P0335", "P0340"),
        "On 2005-2006 Lancers and Outlanders, Mitsubishi found wrong engine computer software can set these codes. Ask a dealer whether " +
            "the update was done before you replace the crankshaft or camshaft sensor.",
        Bulletin("Mitsubishi", "0613006", 10020043),
    ),
    PlaybookVariant(
        listOf(lancer(2006..2006), outlander(2006..2006)),
        codes("P0134", "P0154"),
        "On 2006 Lancers and Outlanders, Mitsubishi found wrong software can set these oxygen sensor codes during warm-up. Ask a dealer " +
            "about the update before you buy a sensor.",
        Bulletin("Mitsubishi", "0613007", 10019920),
    ),
    PlaybookVariant(
        listOf(lancer(2003..2004)),
        codes("P0300"),
        "For 2003-2004 Lancers with P0300, Mitsubishi issued new engine computer software. Ask a dealer whether the update was done.",
        Bulletin("Mitsubishi", "0413007", 10008812),
    ),
    PlaybookVariant(
        listOf(lancer(2002..2003)),
        codes("P0507"),
        "For 2002-2003 Lancers with P0507, Mitsubishi issued new engine computer software. Ask a dealer whether the update was done.",
        Bulletin("Mitsubishi", "0313009", 10005270),
    ),
    PlaybookVariant(
        listOf(lancer(2008..2008)),
        codes("P1320"),
        "For 2008 Lancers with P1320, Mitsubishi issued new engine computer software. Ask a dealer whether the update was done.",
        Bulletin("Mitsubishi", "08-13-006", 10024799),
    ),
)

private const val EVO_COLD_BOOST_FINDING =
    "On 2008-2014 Evos built before late September 2013, Mitsubishi found this code can come on falsely in cold weather, when the " +
        "engine makes boost below 3,000 rpm. A dealer updates the engine computer."

private const val TORQUE_LIMIT_FINDING =
    "On 2008-2014 Evos and Ralliarts, Mitsubishi found small throttle changes at low rpm can pass a limit in the software and turn " +
        "the light on with nothing broken. A dealer updates the engine computer under this service campaign."

private const val SNOW_IN_AIR_CLEANER_FINDING =
    "If this came on during or after a heavy snowstorm, with reduced power, Mitsubishi traced it to snow melting in the air cleaner " +
        "box and water going through the airflow sensor. Dry the air filter and the box, and the fault clears. The lasting fix is to " +
        "change the seal at the bottom of the box so the water drains out. It does not apply to the turbo cars."

private const val OUTLANDER_SPORT_EGR_FINDING =
    "On 2019-2023 Outlander Sports, Mitsubishi fixed this exhaust gas recirculation code with new engine computer software. Ask for the " +
        "update before you replace the EGR valve."
