package app.otto.voice

internal data class YearChecked(val call: ModelEvent.ToolCall, val note: String?)

internal object SaidYear {
    private val NAMES_A_CAR = setOf(OttoTool.SaveCarDetails.toolName, OttoTool.UseAnotherCar.toolName)

    const val NOT_SAID =
        "Year left out: the user has not said this car's year. Ask them for it, or leave it unknown. Never say they gave a year."

    fun checked(call: ModelEvent.ToolCall, userLines: List<String>, car: CarSnapshot): YearChecked {
        val knownYear = if (call.name == OttoTool.UseAnotherCar.toolName) (car as? CarSnapshot.Guest)?.guest?.details?.year else yearOf(car)
        val sent = call.arguments[CarDetailsArguments.YEAR]?.trim()?.toDoubleOrNull()?.toInt()
        val unsaid = call.name in NAMES_A_CAR && sent != null && sent != knownYear && userLines.none { heardIn(sent, it) }
        return if (unsaid) YearChecked(call.copy(arguments = call.arguments - CarDetailsArguments.YEAR), NOT_SAID) else YearChecked(call, null)
    }

    private fun yearOf(car: CarSnapshot): Int? = when (car) {
        CarSnapshot.NoCar -> null
        is CarSnapshot.Guest -> car.guest.details.year
        is CarSnapshot.NotScanned -> car.setup.details.year
        is CarSnapshot.Scanned -> car.setup.details.year
    }

    fun heardIn(year: Int, line: String): Boolean {
        val words = " " + line.lowercase().replace(Regex("[^a-z0-9'’]+"), " ").replace('’', '\'').trim() + " "
        return spokenForms(year).any { " $it " in words }
    }

    private fun spokenForms(year: Int): List<String> {
        val century = year / 100
        val rest = year % 100
        val twoDigits = rest.toString().padStart(2, '0')
        val restWords = belowHundred(rest)
        val shortWords = listOfNotNull(restWords.takeIf { rest > 20 && rest % 10 != 0 })
        val digitForms = listOf("$year", "'$twoDigits", twoDigits) + shortWords
        val centuryWords = CENTURIES[century] ?: return digitForms
        val spelled = when {
            rest == 0 -> listOf("$centuryWords hundred")
            rest < 10 -> listOf("$centuryWords oh $restWords", "$centuryWords o $restWords", "oh $restWords", "o $restWords", "zero $restWords")
            else -> listOf("$centuryWords $restWords")
        }
        val thousands = when {
            century != 20 -> emptyList()
            rest == 0 -> listOf("two thousand")
            else -> listOf("two thousand $restWords", "two thousand and $restWords")
        }
        return digitForms + spelled + thousands
    }

    private fun belowHundred(number: Int): String = when {
        number < 20 -> ONES[number]
        number % 10 == 0 -> TENS[number / 10]
        else -> "${TENS[number / 10]} ${ONES[number % 10]}"
    }

    private val CENTURIES = mapOf(19 to "nineteen", 20 to "twenty")
    private val ONES = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen",
    )
    private val TENS = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")
}
