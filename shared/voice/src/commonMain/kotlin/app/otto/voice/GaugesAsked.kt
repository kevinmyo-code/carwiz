package app.otto.voice

internal data class GaugesAsked(val readings: Set<String>, val missing: Set<String>) {
    private enum class Gauge(val inName: String, vararg val words: String) {
        Coolant("coolant temperature", "coolant", "overheat", "overheats", "overheating", "overheated"),
        IntakeAir("intake air temperature", "intake air", "intake temp", "intake temperature"),
        EngineSpeed("engine speed", "rpm", "rpms", "revs", "revving", "tach", "tachometer", "idle", "idles", "idling"),
        VehicleSpeed("vehicle speed", "mph", "kph", "how fast", "speedometer"),
        Voltage("control module voltage", "volt", "volts", "voltage", "battery", "alternator", "charging"),
        FuelTrim("fuel trim", "trim", "trims", "lean", "rich"),
        FuelLevel("fuel level", "fuel level", "gas level", "gas left", "gas is left", "fuel left", "fuel is left", "tank"),
        Oxygen("oxygen sensor", "o2", "oxygen", "lambda", "air fuel"),
        EngineLoad("engine load", "engine load"),
        Throttle("throttle position", "throttle"),
        Timing("timing advance", "timing advance", "ignition timing"),
        MassAirFlow("mass air flow", "maf", "mass air flow", "air flow", "airflow"),
        ;

        fun namesIn(names: Set<String>): List<String> = names.filter { inName in it }
    }

    companion object {
        fun of(live: LiveWindow, said: String?, before: List<ModelMessage>): GaugesAsked {
            val read = live.series.map { it.name }.toSet()
            val names = read + live.state.namesNotSupported
            val asked = said?.let { namesByGauge(UserCues.wordsOf(it), names, before) }.orEmpty()
            return GaugesAsked(asked.flatten().toSet(), asked.filter { gauge -> gauge.none { it in read } }.flatten().toSet())
        }

        private fun namesByGauge(words: String, names: Set<String>, before: List<ModelMessage>): List<List<String>> {
            val gauges = gaugesIn(words)
            return when {
                gauges.isNotEmpty() -> gauges.map { it.namesIn(names) }
                ANOTHER_WARM_THING.containsMatchIn(words) -> emptyList()
                words.hasAny(THE_READINGS) -> listOf(names.toList())
                words.hasAny(A_NUMBER) -> UserCues.lastExchange(before)?.let { gaugesIn(UserCues.wordsOf(it)) }.orEmpty().map { it.namesIn(names) }
                else -> emptyList()
            }
        }

        private val THE_READINGS = listOf("reading", "readings", "numbers", "gauges", "live data", "live values")

        private val A_NUMBER = listOf(
            "how high", "how low", "how much", "how many", "how far off", "what is it at", "what's it at", "what is it now", "what's it now",
            "what number", "exactly", "degrees", "percent",
        )

        private val HOW_HOT = listOf("temp", "temps", "temperature", "temperatures", "hot")

        private val ANOTHER_WARM_THING = Regex(
            listOf(
                "oil", "transmission", "trans", "tranny", "gearbox", "clutch", "differential", "diff",
                "outside", "outdoors", "ambient", "weather", "inside", "interior", "cabin", "seats?", "floor", "vents?", "air", "a ?c", "heater",
                "intake", "turbos?", "intercooler", "exhaust", "catalyst", "catalytic", "converter", "cats?",
                "brakes?", "rotors?", "t[iy]res?", "wheels?", "hubs?", "bearings?", "batter(y|ies)", "alternator",
            ).joinToString("|", prefix = "\\b(", postfix = ")\\b"),
        )

        private fun gaugesIn(words: String): List<Gauge> =
            Gauge.entries.filter { words.hasAny(it.words.asList()) || it == Gauge.Coolant && asksHowHotTheEngineIs(words) }

        private fun asksHowHotTheEngineIs(words: String): Boolean = words.hasAny(HOW_HOT) && !ANOTHER_WARM_THING.containsMatchIn(words)

        private fun String.hasAny(phrases: List<String>): Boolean = phrases.any { " $it " in " $this " }
    }
}
