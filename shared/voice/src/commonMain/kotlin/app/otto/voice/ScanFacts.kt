package app.otto.voice

internal object ScanFacts {
    private const val FROM_THE_LAST_SCAN = "No adapter is connected, so these codes come from the last scan, not from the car now."

    private const val NONE_IN_THE_LAST_SCAN = "Say \"your last scan showed none\", never that no codes are stored right now."

    fun lines(codes: List<CarCode>?, notRead: List<String>): List<String> = withNotRead("- Trouble codes: ${codesSaid(codes)}.", notRead)

    fun lastScanLines(codes: List<CarCode>?, notRead: List<String>, live: Boolean): List<String> = when {
        live || codes == null -> lines(codes, notRead)
        codes.isEmpty() -> withNotRead("- Trouble codes in the last scan: none. $FROM_THE_LAST_SCAN $NONE_IN_THE_LAST_SCAN", notRead)
        else -> withNotRead("- Trouble codes in the last scan: ${codesSaid(codes)}. $FROM_THE_LAST_SCAN", notRead)
    }

    private const val PENDING = "pending, not stored: the car has seen it once but has not confirmed it, so it has not turned the light on. " +
        "Call it pending, never stored or set"

    fun codesSaid(codes: List<CarCode>?): String =
        codes?.joinToString("; ", transform = ::codeSaid)?.ifEmpty { "none" } ?: "not read in that scan"

    private fun codeSaid(code: CarCode): String =
        if (code.pendingOnly) "${code.code} (${code.meaning}; $PENDING)" else "${code.code} (${code.meaning})"

    private fun withNotRead(codesLine: String, notRead: List<String>): List<String> = listOfNotNull(
        codesLine,
        "- Not read in that scan: ${notRead.joinToString()}.".takeIf { notRead.isNotEmpty() },
    )
}
