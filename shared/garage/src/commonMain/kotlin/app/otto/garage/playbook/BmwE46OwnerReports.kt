package app.otto.garage.playbook

private const val M56_AIR_HOSE_BULLETIN =
    "https://charm.li/BMW/2004/325i%20Sedan%20%28E46%29%20L6-2.5L%20%28M56%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/" +
        "Customer%20Interest/Emissions%20-%20MIL%20ON%2FCode%202761%20Stored%20in%20DME%20memory/"

internal val BMW_E46_OWNER_REPORTS = listOf(
    PlaybookVariant(
        E46_SIXES,
        codes("P0170", "P0171", "P0173", "P0174", "P1083", "P1085", "P1188", "P1189"),
        "On E46 3 Series sixes, these codes usually come from aged rubber leaking air: the two intake boots between the MAF sensor " +
            "and the throttle, or the small tube on the lower one; the crankcase vent (CCV) hoses; or the DISA valve O-ring. On 1999 " +
            "and 2000 cars, P0170, P0173, P1188, and P1189 can also mean too much fuel, so run the fuel trim test first. Test: look " +
            "at both boots, their undersides too, check the oil filler cap seal and the brake booster hose, and listen for a hiss " +
            "at idle; a smoke test finds the rest. Fix: replace the part that leaks.",
        OwnerReports(
            listOf(
                "https://www.zhpmafia.com/forums/archive/index.php/t-8303.html",
                "https://xoutpost.com/x5-e53-forum/107838-p1083-p1085-p0171-print.html",
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/23-FUEL-Air_Intake_Ducts_Replacement/23-FUEL-Air_Intake_Ducts_Replacement.htm",
            ),
        ),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0128"),
        "On E46 sixes, a thermostat that is stuck open makes the engine warm up slowly, and the heater may be weak. Run the " +
            "thermostat test. Fix: a new thermostat, which comes as one part with its housing, and a new seal, then bleed the " +
            "cooling system with the engine cold. If it sticks shut instead and the gauge climbs, stop driving at once.",
        OwnerReports(
            listOf(
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/30-WATER-Removing_Your_Thermostat/30-WATER-Removing_Your_Thermostat.htm",
                "https://workshop-manuals.com/bmw/3_series_e46/330i_m54_sal/2_repair_instructions/" +
                    "11__engine_(m54)/53__thermostat_and_connections/1_ra__removing_and_installing_replacing_coolant_thermostat_(m52tu___m54___m56)/",
            ),
        ),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On E46 sixes, owners often trace a misfire to an aging ignition coil or worn spark plugs. A leaking valve cover " +
            "gasket adds to it, because oil runs into the plug wells and ruins the rubber coil boots. Test: with the ignition " +
            "off, swap the misfiring cylinder's coil with a neighbor and see if the misfire count moves with it. While the coil " +
            "is out, look for oil on " +
            "the boot. If the misfire wanders and you hear a hiss under the intake manifold, check the crankcase vent hoses. " +
            "Fix: the bad coil, new plugs, and a valve cover gasket if the wells are oily.",
        OwnerReports(
            listOf(
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/16-ENGINE-Tackling_Your_Valve_Cover/16-ENGINE-Tackling_Your_Valve_Cover.htm",
                "https://www.fcpeuro.com/blog/how-to-replace-a-bmw-330xi-pcv-system-m52tu-and-m54",
            ),
        ),
    ),
    PlaybookVariant(
        E46_M52TU,
        codes("P1519", "P1520", "P1522", "P1523"),
        "On 1999 and 2000 E46 sixes, a VANOS specialist blames faults like this one on hardened seals inside the VANOS unit, which " +
            "moves the camshafts. Signs are weak pull below 3,000 rpm, a rough idle, and jolts or a stall after a cold start. Test: " +
            "check the oil level first, since VANOS runs on oil pressure. If the car jolts after a cold start, stop the engine, unplug " +
            "the intake VANOS solenoid, and start it again. If the jolts stop, the VANOS seals are the likely cause. Fix: a seal kit " +
            "for the VANOS unit, or a new solenoid if a shop's test shows that is the bad part.",
        OwnerReports(listOf("https://beisansystems.com/?p=120")),
    ),
    PlaybookVariant(
        E46_SIXES.madeIn(2001..2006),
        codes("P0011", "P0012", "P0014", "P0015"),
        "On E46 sixes from 2001 on, check the oil level first, because VANOS, which moves the camshafts, runs on oil pressure. Then " +
            "have a shop check the camshaft timing before you buy a VANOS seal kit. One owner of a BMW X5 with the same M54 engine had " +
            "P0011 and P0014, and neither a seal kit nor a new intake camshaft sensor cleared them. A timing chain guide had snapped " +
            "in half. Setting the camshaft timing cleared both codes. Have it checked soon, because a loose chain can ruin the engine.",
        OwnerReports(
            listOf(
                "https://xoutpost.com/x5-e53-forum/111386-solved-how-does-one-address-p0014-dtc-104-p0011-dtc-103-a-4-print.html",
                "https://xoutpost.com/x5-e53-forum/111386-solved-how-does-one-address-p0014-dtc-104-p0011-dtc-103-a-5-print.html",
            ),
        ),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0340", "P0341", "P0344", "P0365", "P0366", "P0369"),
        "On E46 sixes, the camshaft sensors wear out, and owners warn that these engines are fussy about aftermarket " +
            "replacements. P0340 to P0344 point to the intake sensor, and P0365 to P0369 to the exhaust sensor. Test: with the " +
            "ignition off, unplug the sensor and look inside the connector. Oil in there means the sensor is failing. If a new " +
            "sensor is " +
            "already fitted, ask what brand it is. Fix: a genuine BMW sensor with a new O-ring, then clear the code. If it " +
            "returns, have a shop check the wiring.",
        OwnerReports(
            listOf(
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/19-FUEL-Camshaft_Sensor_Replacement/19-FUEL-Camshaft_Sensor_Replacement.htm",
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/106-FUEL-Camshaft_Sensor_Testing/106-FUEL-Camshaft_Sensor_Testing.htm",
                "https://xoutpost.com/x5-e53-forum/111386-how-does-one-address-p0014-dtc-104-p0011-dtc-103-a-print.html",
            ),
        ),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0335", "P0336", "P0339"),
        "On E46 sixes, the crankshaft sensor sits in the engine block below the starter. When it fails, the engine stalls, " +
            "takes a long time to start, or cranks and never fires. Several owners replaced the sensor and still had the fault, so " +
            "check the wiring as well. Test: watch the engine speed while the engine cranks. If it stays at zero, the computer " +
            "is probably not getting the crank signal. A reading above zero does not clear the sensor, because the computer can " +
            "fall back on a camshaft sensor. Then look at the sensor's plug and wire from below, with the engine off and the car " +
            "on jack stands, never on a jack alone. Fix: repair the wire if it is chafed, or fit a new sensor with its O-ring.",
        OwnerReports(listOf("https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/21-FUEL-Crankshaft_Sensor_Replacement/21-FUEL-Crankshaft_Sensor_Replacement.htm")),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0411", "P0491", "P0492", "P1421", "P1423", "P1432"),
        "On E46 sixes, the secondary air pump blows air into the exhaust for a short time after a cold start. The check valve is " +
            "the part that fails most, and BMW has also found bad vacuum hoses to that valve on some of these cars. Test: start the " +
            "engine cold and listen for the pump. If it runs, stop the engine, let it cool, then squeeze the rubber vacuum hoses and " +
            "look for cracks. If the check valve has no small vacuum hose, it is probably the later kind that the pump's own pressure " +
            "opens, so check the valve itself. If the pump stays silent, check its fuse, relay, and power. Fix: the vacuum hoses " +
            "first, since they are cheap, then the check valve, then the pump. Fit new hoses dry, because grease or silicone spray " +
            "can make the valves stick.",
        OwnerReports(
            listOf(
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/27-FUEL-Replacing_Your_Secondary_Air_Components/27-FUEL-Replacing_Your_Secondary_Air_Components.htm",
                M56_AIR_HOSE_BULLETIN,
            ),
        ),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0442", "P0455", "P0456"),
        "On the E46, once a new fuel cap has not helped, owners report two causes. One is the purge valve near the air " +
            "filter box, which stops sealing. The other is a rusted connector on the tank vent hoses, hidden behind the rear " +
            "right wheel liner. Test: with the car on a jack stand, take off that wheel and liner and look at the hoses. A " +
            "smoke test finds either one. On 2001 and newer cars the shop should use nitrogen and connect at the leak pump's fresh " +
            "air line, because pressure from outside can show a false leak at the pump. If the crankcase vent was just replaced, " +
            "check that the purge hose went back in the right place. Fix: replace the part that leaks.",
        OwnerReports(
            listOf(
                "https://www.zhpmafia.com/forums/archive/index.php/t-6082.html",
                "https://www.zhpmafia.com/forums/archive/index.php/t-13365.html",
            ),
        ),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0505", "P0506", "P0507"),
        "E46 sixes have an idle control valve as well as an electronic throttle, so the valve can still be the fault. " +
            "Test: read the fuel trims at a warm idle and again at 2,500 rpm. If they are high only at idle, look for a vacuum " +
            "leak first, starting with the intake boot and the crankcase vent hoses. If the trims are normal, switch the " +
            "ignition off, let the engine cool, disconnect the battery, and take the valve out to see if it is dirty or stuck. " +
            "Fix: the leak, or a clean or new valve with a new gasket, then clear the code.",
        OwnerReports(
            listOf(
                "https://workshop-manuals.com/bmw/3_series_e46/330i_m54_sal/2_repair_instructions/" +
                    "13__fuel_system_(m54)/41__speed_governor/1_ra__replacing_idle_speed_control_valve_(m52tu_m54)/",
            ),
        ),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0101", "P0102"),
        "On E46 sixes, some owners fit a new airflow sensor for these codes and still have the fault. Test: look at the " +
            "engine speed saved with the code. A vacuum leak usually sets a code at idle, and a bad airflow sensor sets one " +
            "while driving, at higher rpm. Then check the intake boot behind the sensor for cracks. With the engine idling, an " +
            "airflow reading stuck at zero means the sensor or its wiring is dead. Fix: the leak or the wiring first, then the " +
            "sensor.",
        OwnerReports(listOf("https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/22-FUEL-Mass_Air_Flow_Sensor_Replacement/22-FUEL-Mass_Air_Flow_Sensor_Replacement.htm")),
    ),
    PlaybookVariant(
        E46_M3,
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On the E46 M3, check for oil in the spark plug wells. The valve cover gasket and the six plug tube seals leak with " +
            "age, and the oil reaches the coils and plugs. One owner of a 2005 M3 cured a misfire with new coils and plugs. " +
            "Test: with the ignition off, pull the misfiring cylinder's coil and look for oil. Then swap the coil with a neighbor and " +
            "see if the " +
            "misfire count moves with it. Fix: the bad coil or plugs, and the cover gasket with all six tube seals if the wells " +
            "are oily.",
        OwnerReports(
            listOf(
                "https://www.fcpeuro.com/blog/how-to-replace-s54-valve-cover-gaskets",
                "https://nam3forum.com/forums/forum/main-forum/e46-2001-2006/26646-feedback-on-codes-engine-mis-fire",
            ),
        ),
    ),
    PlaybookVariant(
        E46_M3,
        codes("P0010", "P0013", "P1525", "P1531"),
        "On the E46 M3, a VANOS specialist finds that these codes usually mean cracked solder joints inside the VANOS solenoid " +
            "pack, the black box on the VANOS unit. Test: with the engine off and cold, unplug the pack, clean both halves of the " +
            "connector with electronic contact cleaner, let them dry, plug it back in, and clear the code. " +
            "The fault often comes and goes, so drive the " +
            "car before you trust the result. Fix: a new or repaired solenoid pack if the code returns.",
        OwnerReports(listOf("https://beisansystems.com/?p=130")),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P1397"),
        "On E46 sixes, this code has two usual causes. The first is the exhaust camshaft sensor, which fails often. The " +
            "second is hardened seals in the VANOS unit, which moves the camshafts. Test: with the ignition off, unplug the " +
            "exhaust camshaft sensor, " +
            "at the front of the engine on the exhaust side, and look for oil inside the connector. Oil there means the sensor " +
            "is failing. Fix: fit a genuine BMW sensor with a new O-ring first, because it is the smaller job. If the code " +
            "comes back with a genuine sensor in place, plan on a seal kit for the VANOS unit.",
        OwnerReports(
            listOf(
                "https://beisansystems.com/?p=120",
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/19-FUEL-Camshaft_Sensor_Replacement/19-FUEL-Camshaft_Sensor_Replacement.htm",
            ),
        ),
    ),
)
