package app.otto.voice

internal object GaugesAsked {
    fun of(live: LiveWindow, said: String?, before: List<ModelMessage>): Set<String> {
        val words = said?.let(UserCues::wordsOf) ?: return emptySet()
        val names = (live.series.map { it.name } + live.state.namesNotSupported).toSet()
        val gauges = gaugesIn(words)
        return when {
            gauges.isNotEmpty() -> names.of(gauges)
            words.hasAny(THE_READINGS) -> names
            words.hasAny(A_NUMBER) -> names.of(UserCues.lastExchange(before)?.let { gaugesIn(UserCues.wordsOf(it)) }.orEmpty())
            else -> emptySet()
        }
    }

    private enum class Gauge(val inName: String, vararg val words: String) {
        Coolant("coolant temperature", "coolant", "temp", "temps", "temperature", "temperatures", "hot", "overheat", "overheating", "overheated"),
        IntakeAir("intake air temperature", "intake air", "intake temp"),
        EngineSpeed("engine speed", "rpm", "rpms", "revs", "revving", "tach", "tachometer", "idle", "idles", "idling"),
        VehicleSpeed("vehicle speed", "mph", "kph", "how fast", "speedometer"),
        Voltage("control module voltage", "volt", "volts", "voltage", "battery", "alternator", "charging"),
        FuelTrim("fuel trim", "trim", "trims", "lean", "rich"),
        FuelLevel("fuel level", "fuel level", "gas level", "gas left", "fuel left", "tank"),
        Oxygen("oxygen sensor", "o2", "oxygen", "lambda", "air fuel"),
        EngineLoad("engine load", "engine load"),
        Throttle("throttle position", "throttle"),
        Timing("timing advance", "timing advance", "ignition timing"),
        MassAirFlow("mass air flow", "maf", "mass air flow", "air flow", "airflow"),
    }

    private val THE_READINGS = listOf("reading", "readings", "numbers", "gauges", "live data", "live values")

    private val A_NUMBER = listOf(
        "how high", "how low", "how much", "how many", "how far off", "what is it at", "what's it at", "what is it now", "what's it now",
        "what number", "exactly", "degrees", "percent",
    )

    private fun gaugesIn(words: String): List<Gauge> = Gauge.entries.filter { words.hasAny(it.words.asList()) }

    private fun String.hasAny(phrases: List<String>): Boolean = phrases.any { " $it " in " $this " }

    private fun Set<String>.of(gauges: List<Gauge>): Set<String> = filterTo(mutableSetOf()) { name -> gauges.any { it.inName in name } }
}
