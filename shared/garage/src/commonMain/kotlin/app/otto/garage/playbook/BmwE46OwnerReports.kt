package app.otto.garage.playbook

internal val BMW_E46_OWNER_REPORTS = listOf(
    PlaybookVariant(
        E46_SIXES,
        codes("P0171", "P0174", "P1083", "P1085"),
        "On E46 3 Series sixes, these codes usually come from aged rubber leaking air: the intake boot between the MAF sensor and " +
            "the throttle, cracked on its underside; the crankcase vent (CCV) hoses; the DISA valve O-ring; the oil filler cap " +
            "seal; or the brake booster hose. Test: look under the intake boot, check the oil cap seal, and listen for a hiss at " +
            "idle; a smoke test finds the rest. Fix: replace the leaking part, often the boot and CCV hoses together.",
        OwnerReports(
            listOf(
                "https://catatwo.github.io/e46vault/problems/vacuum-leaks",
                "https://xoutpost.com/x5-e53-forum/107838-p1083-p1085-p0171-print.html",
                "https://www.zhpmafia.com/forums/archive/index.php/t-8303.html",
            ),
        ),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0128"),
        "On E46 sixes, the thermostat sticking open is the usual cause of P0128: slow warm-up, a lukewarm heater, and worse " +
            "fuel economy. Run the thermostat test. Fix: a new thermostat and gasket, then bleed the cooling system. If it sticks " +
            "shut instead and the gauge climbs, stop driving at once.",
        OwnerReports(listOf("https://catatwo.github.io/e46vault/problems/thermostat")),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On E46 sixes, owners trace most misfires to an aging ignition coil or worn spark plugs. A leaking valve cover " +
            "gasket adds to it, because oil runs into the plug wells and ruins the rubber coil boots. Test: swap the misfiring " +
            "cylinder's coil with a neighbor and see if the misfire count moves with it. While the coil is out, look for oil on " +
            "the boot. If the misfire wanders and you hear a hiss under the intake manifold, check the crankcase vent hoses. " +
            "Fix: the bad coil, new plugs, and a valve cover gasket if the wells are oily.",
        OwnerReports(
            listOf(
                "https://catatwo.github.io/e46vault/problems/ignition-coils",
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/16-ENGINE-Tackling_Your_Valve_Cover/16-ENGINE-Tackling_Your_Valve_Cover.htm",
                "https://www.fcpeuro.com/blog/how-to-replace-a-bmw-330xi-pcv-system-m52tu-and-m54",
            ),
        ),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0011", "P0012", "P0014", "P0015", "P1519", "P1520", "P1523"),
        "On E46 sixes, owners trace these codes to hardened seals inside the VANOS unit, which moves the camshafts. Signs " +
            "are weak pull at low rpm, a rough cold idle, and hesitation. Test: check the oil first, since low or old oil makes " +
            "it worse. On a 1999 or 2000 car that jolts after a cold start, unplug the intake VANOS solenoid. If the jolts " +
            "stop, the VANOS unit is the likely cause. Fix: a seal kit for the VANOS unit, or a new solenoid if a shop's test " +
            "shows that is the bad part.",
        OwnerReports(
            listOf(
                "https://catatwo.github.io/e46vault/problems/vanos",
                "https://beisansystems.com/?p=120",
            ),
        ),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0340", "P0341", "P0344", "P0365", "P0366", "P0369"),
        "On E46 sixes, the camshaft sensors wear out, and owners report that a cheap replacement can bring the code back or " +
            "make the car stall. P0340 to P0344 point to the intake sensor, and P0365 to P0369 to the exhaust sensor. Test: " +
            "unplug the sensor and look inside the connector. Oil in there means the sensor is failing. If a new sensor is " +
            "already fitted, ask what brand it is. Fix: a genuine BMW sensor with a new O-ring, then clear the code. If it " +
            "returns, have a shop check the wiring.",
        OwnerReports(
            listOf(
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/19-FUEL-Camshaft_Sensor_Replacement/19-FUEL-Camshaft_Sensor_Replacement.htm",
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/106-FUEL-Camshaft_Sensor_Testing/106-FUEL-Camshaft_Sensor_Testing.htm",
            ),
        ),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0335", "P0336", "P0339"),
        "On E46 sixes, the crankshaft sensor sits in the engine block below the starter. When it fails, the engine stalls, " +
            "restarts badly when hot, or cranks and never fires. Several owners replaced the sensor and still had the fault, so " +
            "check the wiring as well. Test: watch the engine speed while the engine cranks. If it stays at zero, the computer " +
            "is probably not getting the crank signal. Then look at the sensor's plug and wire from below. Fix: repair the wire " +
            "if it is chafed, or fit a new sensor with its O-ring.",
        OwnerReports(listOf("https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/21-FUEL-Crankshaft_Sensor_Replacement/21-FUEL-Crankshaft_Sensor_Replacement.htm")),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0411", "P0491", "P0492"),
        "On E46 sixes, the secondary air pump blows air into the exhaust for a short time after a cold start. Owners often " +
            "find that the pump is fine and a short rubber vacuum hose has crumbled, either at the check valve or under the " +
            "intake manifold. The check valve is the part that fails most. Test: start the engine cold and listen for the pump. " +
            "If it runs, squeeze the rubber vacuum hoses and look for cracks. If it stays silent, check its fuse, relay, and " +
            "power. Fix: the vacuum hoses first, then the check valve, then the pump.",
        OwnerReports(
            listOf(
                "https://www.bmwcca.org/node/109276",
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/27-FUEL-Replacing_Your_Secondary_Air_Components/27-FUEL-Replacing_Your_Secondary_Air_Components.htm",
            ),
        ),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0442", "P0455", "P0456"),
        "On the E46, once a new fuel cap has not helped, owners report two causes. One is the purge valve near the air " +
            "filter box, which stops sealing. The other is a rusted connector on the tank vent hoses, hidden behind the rear " +
            "right wheel liner. Test: with the car on a jack stand, take off that wheel and liner and look at the hoses. A " +
            "smoke test finds either one. If the crankcase vent was just replaced, check that the purge hose went back in the " +
            "right place. Fix: replace the part that leaks.",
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
            "Vacuum leaks are the most common cause, and a dirty or sticking valve comes next. Test: read the fuel trims at a " +
            "warm idle and again at 2,500 rpm. If they are high only at idle, look for a vacuum leak first, starting with the " +
            "intake boot and the crankcase vent hoses. If the trims are normal, take the valve out and see if it is dirty or " +
            "stuck. Fix: the leak, or a clean or new valve, then the idle relearn.",
        OwnerReports(listOf("https://catatwo.github.io/e46vault/engine/intake/idle-control")),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0101", "P0102"),
        "On E46 sixes, some owners fit a new airflow sensor for these codes and still have the fault. Test: look at the " +
            "engine speed saved with the code. A vacuum leak usually sets a code at idle, and a bad airflow sensor sets one " +
            "while driving, at higher rpm. Then check the intake boot behind the sensor for cracks. With the engine idling, an " +
            "airflow reading stuck at zero means the sensor or its wiring is dead. An oiled air filter can also foul the " +
            "sensor. Fix: the leak or the wiring first, then the sensor.",
        OwnerReports(
            listOf(
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/22-FUEL-Mass_Air_Flow_Sensor_Replacement/22-FUEL-Mass_Air_Flow_Sensor_Replacement.htm",
                "https://catatwo.github.io/e46vault/engine/intake/maf-sensor",
            ),
        ),
    ),
    PlaybookVariant(
        E46_M3,
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On the E46 M3, check for oil in the spark plug wells. The valve cover gasket and the six plug tube seals leak with " +
            "age, and the oil reaches the coils and plugs. One owner of a 2005 M3 cured a misfire with new coils and plugs. " +
            "Test: pull the misfiring cylinder's coil and look for oil. Then swap the coil with a neighbor and see if the " +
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
            "pack, the black box on the VANOS unit. Test: with the engine off, unplug the pack, clean both halves of the connector " +
            "with electronic contact cleaner, plug it back in, and clear the code. The fault often comes and goes, so drive the " +
            "car before you trust the result. Fix: a new or repaired solenoid pack if the code returns.",
        OwnerReports(listOf("https://beisansystems.com/?p=130")),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P1397"),
        "On E46 sixes, this code has two usual causes. The first is the exhaust camshaft sensor, which fails often. The " +
            "second is hardened seals in the VANOS unit, which moves the camshafts. Test: unplug the exhaust camshaft sensor, " +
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
