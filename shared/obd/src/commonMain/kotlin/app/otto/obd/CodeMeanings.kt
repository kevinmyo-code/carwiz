package app.otto.obd

sealed interface CodeMeaning {
    data class Known(val text: String) : CodeMeaning
    data class MakerKnown(val text: String, val family: MakerFamily) : CodeMeaning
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

object CodeMeanings {
    private val makerRanges = listOf("P1", "P30", "P31", "P32", "P33", "B1", "B2", "C1", "C2", "U1", "U2")

    private val genericRows: String by lazy { "\n$saeGenericCodesCsv\n" }

    private val makerLists: Map<MakerFamily, Map<DtcCode, String>> by lazy {
        makerCodesCsv.lineSequence()
            .filter(String::isNotEmpty)
            .map { it.split(',', limit = 3) }
            .groupBy({ (family) -> MakerFamily.valueOf(family) }, { (_, code, title) -> codeIn(code) to unquoted(title) })
            .mapValues { (_, rows) -> rows.toMap() }
    }

    fun of(code: DtcCode, make: String?): CodeMeaning =
        generic(code)?.let(CodeMeaning::Known) ?: makerListed(code, MakerFamily.of(make)) ?: makerSpecific(code) ?: CodeMeaning.Unknown

    private fun generic(code: DtcCode): String? {
        val row = "\n${code.value},"
        val at = genericRows.indexOf(row)
        if (at < 0) return null
        val title = at + row.length
        return unquoted(genericRows.substring(title, genericRows.indexOf('\n', title)))
    }

    private fun makerListed(code: DtcCode, family: MakerFamily?): CodeMeaning.MakerKnown? {
        family ?: return null
        return makerLists[family]?.get(code)?.let { CodeMeaning.MakerKnown(it, family) }
    }

    private fun makerSpecific(code: DtcCode): CodeMeaning.MakerSpecific? = when {
        makerRanges.none(code.value::startsWith) -> null
        code.value.startsWith("P1") -> CodeMeaning.MakerSpecific(CodeArea.of(code.value[2]))
        else -> CodeMeaning.MakerSpecific(null)
    }

    private fun codeIn(field: String): DtcCode = checkNotNull(DtcCode.parse(field)) { "maker-codes.csv has a bad code: $field" }

    private fun unquoted(field: String): String =
        if (field.startsWith('"')) field.removeSurrounding("\"").replace("\"\"", "\"") else field
}
