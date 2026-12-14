package app.otto.voice

internal object ScanFacts {
    fun lines(codes: List<CarCode>?, notRead: List<String>): List<String> = listOfNotNull(
        "- Trouble codes: ${codesSaid(codes)}.",
        "- Not read in that scan: ${notRead.joinToString()}.".takeIf { notRead.isNotEmpty() },
    )

    fun codesSaid(codes: List<CarCode>?): String =
        codes?.joinToString("; ") { "${it.code} (${it.meaning})" }?.ifEmpty { "none" } ?: "not read in that scan"
}
