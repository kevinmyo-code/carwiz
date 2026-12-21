package app.otto.garage.playbook

internal val BMW_E46_OWNER_REPORTS = listOf(
    PlaybookVariant(
        E46_SIXES,
        codes("P0171", "P0174"),
        "On E46 3 Series sixes, these codes usually come from aged rubber leaking air: the intake boot between the MAF sensor and " +
            "the throttle, cracked on its underside; the crankcase vent (CCV) hoses; the DISA valve O-ring; the oil filler cap " +
            "seal; or the brake booster hose. Test: look under the intake boot, check the oil cap seal, and listen for a hiss at " +
            "idle; a smoke test finds the rest. Fix: replace the leaking part, often the boot and CCV hoses together.",
        OwnerReports(
            listOf(
                "https://catatwo.github.io/e46vault/problems/vacuum-leaks",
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
)
