package app.otto.obd

sealed interface CodeMeaning {
    data class Known(val text: String) : CodeMeaning
    data object Unknown : CodeMeaning
}

object SaeCodeMeanings {
    private val meanings: Map<DtcCode, String> by lazy {
        saeGenericCodesCsv.lineSequence()
            .mapNotNull { row ->
                val code = DtcCode.parse(row.substringBefore(',')) ?: return@mapNotNull null
                code to unquoted(row.substringAfter(','))
            }
            .toMap()
    }

    fun of(code: DtcCode): CodeMeaning = meanings[code]?.let(CodeMeaning::Known) ?: CodeMeaning.Unknown

    private fun unquoted(field: String): String =
        if (field.startsWith('"')) field.removeSurrounding("\"").replace("\"\"", "\"") else field
}
