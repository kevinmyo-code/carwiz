package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch

private val XJ_FLASH_CODES = listOf(CarMatch("Jeep", setOf("Cherokee"), 1991..1996))
private val XJ_OXYGEN_SENSOR = listOf(CarMatch("Jeep", setOf("Cherokee"), 1991..2001))

internal val JEEP_XJ_SENSOR_GUIDES = listOf(
    RepairGuide(
        id = "xj-flash-codes",
        title = "Read the engine codes from the check engine light, 1991-1996",
        cars = XJ_FLASH_CODES,
        signs = "The check engine light is on and there is no scan tool that fits. A 1991 to 1996 Cherokee flashes its stored codes on the " +
            "check engine light.",
        difficulty = Difficulty.Easy,
        time = "5 to 10 minutes",
        tools = listOf("Pen and paper, or a phone to film the light"),
        parts = emptyList(),
        steps = listOf(
            "Sit in the driver's seat with the engine off.",
            "Turn the key on, off, on, off, and on again, without cranking. Do it within 5 seconds, or within 3 seconds on a 1996. Leave it on.",
            "Watch the check engine light. It stays on for a few seconds, then goes out. The flashes can take up to 30 seconds to start.",
            "Count the flashes. Each code has two digits, with a short pause between the digits and a longer one between codes. Two flashes, a pause, then four flashes is 24.",
            "Write down each code until you see 55, which means the end of the list.",
            "Run it a second time to check your count.",
            "Tell Otto the codes. On most of these years 13 and 14 are the manifold pressure sensor, 17 an engine that stays too cold, 21 the oxygen sensor, 22 the coolant sensor, 24 the throttle sensor, 51 running lean, and 52 running rich.",
            "After the repair, you can clear the codes with the key off by taking the negative battery cable off for a minute. Write down the radio presets first.",
        ),
        cautions = listOf(
            "A code names a circuit or a condition, not a part to buy. Test before you replace anything.",
            "Read the codes before you disconnect the battery, since that erases them. A 12 can only mean that the battery was disconnected lately.",
            "On a Jeep without air conditioning, 33 can show with nothing wrong.",
            "A 1996 has the OBD2 plug too, and an adapter there gives more detail.",
        ),
        source = "https://charm.li/Jeep/1995/Cherokee%204WD%20L6-242%204.0L%20VIN%20S%20MFI/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Reading%20and%20Clearing%20Diagnostic%20Trouble%20Codes/Reading%20Diagnostic%20Trouble%20Codes/",
        runsTheEngine = false,
    ),
    RepairGuide(
        id = "xj-oxygen-sensor",
        title = "Oxygen sensor",
        cars = XJ_OXYGEN_SENSOR,
        signs = "A worn oxygen sensor or a dead sensor heater sets oxygen sensor codes, or flash code 21 on an older Cherokee, and can make it " +
            "use more fuel. Check for a blown fuse, bad wiring and an exhaust leak first.",
        difficulty = Difficulty.Moderate,
        time = "1 hour for each sensor",
        tools = listOf("Floor jack and jack stands", "Oxygen sensor socket or wrench", "Ratchet or breaker bar", "Torque wrench", "Penetrating oil", "Multimeter", "18 millimeter by 1.5 thread tap, if the threads are rough"),
        parts = listOf("Oxygen sensor made for your year and for the exact position"),
        steps = listOf(
            "Find out which sensor the code names. A 1991 to 1995 has one, in the pipe below the exhaust manifold. A 1996 to 1999 has a second one near the back of the catalytic converter.",
            "On a 2000 or 2001 count them first. A 2000 has two, or four with California emissions, and a 2001 4.0 has four. With four, two sit up by the exhaust manifolds and two below the small converters.",
            "Let the exhaust cool completely. Then raise the Jeep on level ground and set it on jack stands.",
            "Follow the sensor's wire to its plug and unplug it. Pull on the plug, not on the wire.",
            "Measure the heater across the sensor's two heater wires, usually the two white ones. About 4 to 7 ohms, cold, is good. An open circuit means the heater is dead.",
            "Spray the sensor's threads with penetrating oil, wait, and unscrew it with the sensor socket.",
            "Look at the threads in the pipe, and clean them with the tap if they are rough.",
            "Screw the new sensor in by hand. Its threads come coated, so add no anti-seize. Tighten it to 22 foot pounds.",
            "Plug it in, and route the wire the way the old one ran, clear of the exhaust and the driveshaft.",
            "Lower the Jeep, start the engine, clear the codes, and drive it to see if they come back.",
        ),
        cautions = listOf(
            "Never get under the Jeep on a jack alone. Use jack stands.",
            "The exhaust stays hot long after the engine stops. Work on it only when it is cold.",
            "Put no grease in the plug and do not solder the sensor's wires. The sensor breathes through them.",
            "On a 1999, check the fuses first. Chrysler says a blown one often gets good sensors replaced.",
        ),
        source = "https://charm.li/Jeep/2000/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Oxygen%20Sensor/Service%20and%20Repair/",
    ),
)
