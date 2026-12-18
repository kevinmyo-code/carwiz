package app.otto.obd

sealed interface CodeMeaning {
    data class Known(val text: String) : CodeMeaning
    data class MakerSpecific(val area: CodeArea?) : CodeMeaning
    data object Unknown : CodeMeaning
}

enum class CodeArea(val said: String, private val digits: String) {
    FuelAirAndEmissions("fuel and air metering and auxiliary emission controls", "0"),
    FuelAndAir("fuel and air metering", "12"),
    IgnitionOrMisfire("ignition or misfire", "3"),
    AuxiliaryEmissions("auxiliary emission controls", "4"),
    SpeedIdleAndInputs("vehicle speed, idle control and auxiliary inputs", "5"),
    ComputerAndOutputs("computer and output circuits", "6"),
    Transmission("transmission", "789");

    internal companion object {
        fun of(digit: Char): CodeArea? = entries.firstOrNull { digit in it.digits }
    }
}

object SaeCodeMeanings {
    private val makerRanges = listOf("P1", "P30", "P31", "P32", "P33", "B1", "B2", "C1", "C2", "U1", "U2")

    private val meanings: Map<DtcCode, String> by lazy {
        saeGenericCodesCsv.lineSequence()
            .mapNotNull { row ->
                val code = DtcCode.parse(row.substringBefore(',')) ?: return@mapNotNull null
                code to unquoted(row.substringAfter(','))
            }
            .toMap()
    }

    fun of(code: DtcCode): CodeMeaning = meanings[code]?.let(CodeMeaning::Known) ?: makerSpecific(code) ?: CodeMeaning.Unknown

    private fun makerSpecific(code: DtcCode): CodeMeaning.MakerSpecific? = when {
        makerRanges.none(code.value::startsWith) -> null
        code.value.startsWith("P1") -> CodeMeaning.MakerSpecific(CodeArea.of(code.value[2]))
        else -> CodeMeaning.MakerSpecific(null)
    }

    private fun unquoted(field: String): String =
        if (field.startsWith('"')) field.removeSurrounding("\"").replace("\"\"", "\"") else field
}
