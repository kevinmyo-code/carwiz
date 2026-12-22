package app.otto.garage.playbook

private const val WIRING_FIRST = "Check the connector and wiring for corrosion, looseness or chafing before replacing the sensor."
private const val COMES_AND_GOES =
    "so its circuit is not open or shorted at this moment. The fault may come and go: wiggle the connector and wiring with the engine " +
        "running and watch for a jump. Some cars show a stand-in value while the fault is active, so this does not clear the sensor."

internal class SensorWords(private val pinnedLow: String, private val pinnedHigh: String, private val inRange: String, private val notRising: String? = null) {
    fun said(reading: SensorReading): String = when (reading) {
        SensorReading.PinnedLow -> pinnedLow
        SensorReading.PinnedHigh -> pinnedHigh
        SensorReading.InRange -> inRange
        SensorReading.NotRising -> checkNotNull(notRising) { "only a sensor checked during a rev can fail to rise" }
    }
}

internal val Sensor.words: SensorWords
    get() = when (this) {
        Sensor.MassAirFlow -> SensorWords(
            pinnedLow = "the mass air flow sensor reads almost no air with the engine running, so its signal is not reaching the engine " +
                "computer: an unplugged or corroded connector, a broken wire, a blown fuse feeding the sensor, or a failed sensor. $WIRING_FIRST",
            pinnedHigh = "the mass air flow sensor reads far more air than an idling engine can draw: a signal wire shorted to voltage, a " +
                "broken ground wire, or a failed sensor. $WIRING_FIRST",
            inRange = "the mass air flow sensor reads within its range right now, $COMES_AND_GOES The app cannot tell whether the figure " +
                "is accurate: a dirty sensor, or an air leak after it, reads low but in range. Clean it with mass air flow sensor cleaner " +
                "and look for a split intake hose before replacing it.",
        )
        Sensor.IntakeAirTemperature -> SensorWords(
            pinnedLow = "the intake air temperature sensor reads the coldest value its scale allows, which points to an open circuit: an " +
                "unplugged or corroded connector, a broken wire, or a failed sensor. A reading that cold is real only in arctic weather. " +
                "$WIRING_FIRST On many cars the sensor sits inside the mass air flow sensor.",
            pinnedHigh = "the intake air temperature sensor reads hotter than intake air can get, which points to a short: a signal wire " +
                "shorted to ground, or a failed sensor. $WIRING_FIRST",
            inRange = "the intake air temperature sensor reads within its range right now, $COMES_AND_GOES After the car sits overnight, " +
                "the intake air and coolant readings should start close together; a big gap points to the sensor that is off.",
        )
        Sensor.CoolantTemperature -> SensorWords(
            pinnedLow = "the coolant temperature sensor reads the coldest value its scale allows with the engine running, which points to " +
                "an open circuit: an unplugged or corroded connector, a broken wire, or a failed sensor. A reading that cold is real only in " +
                "arctic weather. $WIRING_FIRST",
            pinnedHigh = "the coolant temperature sensor reads hotter than coolant in a running engine can get, which points to a short: a " +
                "signal wire shorted to ground, or a failed sensor. If the temperature gauge also reads hot or the coolant is boiling, " +
                "turn the engine off: it may really be overheating. $WIRING_FIRST",
            inRange = "the coolant temperature sensor reads within its range right now, $COMES_AND_GOES After the car sits overnight, the " +
                "coolant and intake air readings should start close together; a big gap points to the sensor that is off. Low or rusty " +
                "coolant can also upset the reading.",
        )
        Sensor.Throttle -> SensorWords(
            pinnedLow = "the throttle position sensor stays at the bottom of its range, even when the engine revs, which points to a " +
                "signal wire shorted to ground, a lost 5-volt supply to the sensor, or, on some cars, a broken signal wire. " +
                "$WIRING_FIRST On most newer cars the sensor is part of the throttle body.",
            pinnedHigh = "the throttle position sensor stays at the top of its range, as if the throttle were wide open at idle, which " +
                "points to a broken ground or signal wire, or a short to voltage. $WIRING_FIRST On most newer cars the sensor is part " +
                "of the throttle body.",
            inRange = "the throttle position sensor reads within its range and rises when the engine revs, $COMES_AND_GOES Also check " +
                "that a floor mat is not pressing the pedal.",
            notRising = "the throttle position reading barely moves while the engine revs, so the sensor is not following the throttle: a " +
                "worn or failed sensor, or a wiring fault. A car in its fail-safe mode can also hold the throttle still. $WIRING_FIRST On " +
                "most newer cars the sensor is part of the throttle body.",
        )
    }
