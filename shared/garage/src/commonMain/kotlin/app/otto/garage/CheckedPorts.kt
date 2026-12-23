package app.otto.garage

private val bmwE36 = setOf("318i", "318is", "318ti", "323i", "323is", "325i", "325is", "328i", "328is", "M3", "3 Series", "E36")
private val bmwE46 = setOf("323i", "325i", "325xi", "325Ci", "328i", "328Ci", "330i", "330xi", "330Ci", "M3", "3 Series", "E46")
private val bmwF30G20 = setOf("320i", "328i", "330i", "330e", "335i", "340i", "M340i", "3 Series", "F30", "G20")
private val bmwF32G22 = setOf("428i", "430i", "435i", "440i", "M440i", "4 Series", "F32", "G22")
private val bmwFootwell = PortSpot.At(
    "in the driver's footwell, low on the left under the steering wheel, above the footrest by the hood release, behind a small flap",
)
private const val BMW_F30_SOURCE = "https://www.klavkarr.com/location-plug-connector-obd/BMW-serie-3-f30"
private val miata = setOf("MX-5", "Miata", "MX-5 Miata")
private val cherokeeXj = setOf("Cherokee", "XJ")

private fun makersPortPage(car: String) =
    "https://charm.li/$car/Repair%20and%20Diagnosis/Powertrain%20Management/" +
        "Computers%20and%20Control%20Systems/Data%20Link%20Connector/Locations/"

val checkedPorts = PortTable(
    entries = listOf(
        CheckedPort(
            "BMW",
            bmwE36,
            1992..1995,
            PortSpot.NoObd2Port("a round 20-pin BMW plug in the engine bay next to the battery, which needs BMW's own tools"),
            "https://www.klavkarr.com/location-plug-connector-obd/BMW-serie-3-e36-phase1",
        ),
        CheckedPort(
            "BMW",
            bmwE36,
            1996..1998,
            PortSpot.At(
                "under the dashboard on the driver's side, left of the steering column near the clutch, behind a panel marked OBD " +
                    "with a coin screw, with a cap on the plug",
            ),
            "https://k0lee.com/2010/12/finding-the-obd-port-on-a-bmw-e36",
        ),
        CheckedPort(
            "BMW",
            bmwE46,
            1999..2006,
            PortSpot.At("under the dashboard on the driver's side, left of the steering column, behind a cover marked OBD"),
            "https://www.manualslib.com/manual/18582/Bmw-325ci.html?page=143",
        ),
        CheckedPort("BMW", bmwF30G20, 2012..2026, bmwFootwell, BMW_F30_SOURCE),
        CheckedPort("BMW", bmwF32G22, 2014..2026, bmwFootwell, BMW_F30_SOURCE),
        CheckedPort(
            "Mitsubishi",
            setOf("Lancer"),
            2002..2007,
            PortSpot.At("under the dashboard on the driver's side, between the steering column and the center console"),
            makersPortPage("Mitsubishi/2003/Lancer%20L4-2.0L%20SOHC"),
        ),
        CheckedPort(
            "Mitsubishi",
            setOf("Lancer", "Lancer Evolution", "Evo X", "Lancer Sportback"),
            2008..2017,
            PortSpot.At("under the steering wheel, above the pedals, at the front edge of the driver's side dashboard"),
            "https://www.klavkarr.com/location-plug-connector-obd/Mitsubishi-lancer-8",
        ),
        CheckedPort(
            "Mitsubishi",
            setOf("Outlander"),
            2007..2012,
            PortSpot.At("under the steering wheel, above the brake pedal"),
            "https://www.klavkarr.com/location-plug-connector-obd/Mitsubishi-outlander-2",
        ),
        CheckedPort(
            "Honda",
            setOf("Civic"),
            1992..1995,
            PortSpot.NoObd2Port(
                "a blue two-pin check plug under the passenger side of the dashboard, where codes are read by jumping the plug " +
                    "and counting check engine light flashes",
            ),
            "https://workshop-manuals.com/honda/civic/l4-1493cc_1.5l_sohc_(16_valve)/powertrain_management/" +
                "computers_and_control_systems/data_link_connector/component_information/locations/",
        ),
        CheckedPort(
            "Honda",
            setOf("Civic"),
            1996..2000,
            PortSpot.At("under the dashboard on the driver's side, above the left kick panel, next to the hood release"),
            "https://klavkarr.com/location-plug-connector-obd/Honda-civic-5",
        ),
        CheckedPort(
            "Honda",
            setOf("Civic", "Civic Si"),
            2001..2005,
            PortSpot.At("under the dashboard above the pedals, to the right of the gas pedal"),
            "https://www.klavkarr.com/location-plug-connector-obd/Honda-civic-6",
        ),
        CheckedPort(
            "Honda",
            setOf("Civic", "Civic Si", "Civic Type R"),
            2006..2011,
            PortSpot.At("under the dashboard, just right of the steering column"),
            "https://aim-sportline.com/download/ecu/stock/honda/Honda_CivicTypeR-FD2_2006-2011_eng.pdf",
        ),
        CheckedPort(
            "Suzuki",
            setOf("Swift Sport", "ZC31S"),
            2005..2010,
            PortSpot.At("on the underside of the dashboard, on the driver's side"),
            "https://swifttribe.net/wp-content/uploads/2018/02/RS416_Swift_Manual.pdf",
        ),
        CheckedPort(
            "Suzuki",
            setOf("Swift", "Swift Sport"),
            2011..2017,
            PortSpot.At("under the steering wheel, above the pedals"),
            "https://klavkarr.com/location-plug-connector-obd/Suzuki-Swift",
        ),
        CheckedPort(
            "Mazda",
            miata,
            1990..1995,
            PortSpot.NoObd2Port(
                "a black diagnostic box on the driver's side shock tower under the hood, where codes are read by bridging two pins " +
                    "and counting check engine light flashes",
            ),
            "https://miata.net/garage/faultcodes.html",
        ),
        CheckedPort(
            "Mazda",
            miata,
            1996..1997,
            PortSpot.At(
                "under the dashboard just right of the steering column, near the driver's right shin. Its bracket often breaks, " +
                    "so it may hang down toward the center tunnel",
            ),
            "https://grassrootsmotorsports.com/forum/grm/96-miata-obd-i-or-ii/48548/page1",
        ),
        CheckedPort(
            "Mazda",
            miata,
            1999..2005,
            PortSpot.At("low on the left under the steering wheel, by the fuse box"),
            "https://www.klavkarr.com/location-plug-connector-obd/Mazda-mx-5-nb",
        ),
        CheckedPort(
            "Mazda",
            miata,
            2006..2015,
            PortSpot.At("at the bottom edge of the dashboard, left of the steering column near the driver's door, facing down"),
            makersPortPage("Mazda/2008/MX-5%20Miata%20L4-2.0L"),
        ),
        CheckedPort(
            "Nissan",
            setOf("240SX", "Silvia", "180SX", "S13"),
            1989..1994,
            PortSpot.NoObd2Port(
                "a Nissan Consult plug in the fuse panel inside the car, on the driver's side of the dashboard, which needs a Consult cable",
            ),
            makersPortPage("Nissan-Datsun/1992/240SX%20L4-2.4L%20%28KA24DE%29"),
        ),
        CheckedPort(
            "Jeep",
            cherokeeXj,
            1991..1995,
            PortSpot.NoObd2Port(
                "a Chrysler plug in the engine bay near the engine computer. Codes can be read by turning the key on, off, on, " +
                    "off, on and counting check engine light flashes",
            ),
            "https://www.cherokeeforum.com/f2/where-obd-port-91xj-243868",
        ),
        CheckedPort(
            "Jeep",
            cherokeeXj,
            1996..2001,
            PortSpot.At("under the lower edge of the dashboard, left of the steering column near the hood release, uncovered"),
            makersPortPage("Jeep/1998/Cherokee%202WD%20L6-4.0L%20VIN%20S"),
        ),
        CheckedPort(
            "Ford",
            setOf("F-150"),
            2011..2020,
            PortSpot.At("under the steering wheel, above the brake pedal"),
            "https://www.klavkarr.com/location-plug-connector-obd/Ford-f150-12",
        ),
    ),
)
