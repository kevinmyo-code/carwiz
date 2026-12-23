package app.otto.voice

internal object ScanFacts {
    private const val FROM_THE_LAST_SCAN = "No adapter is connected, so these codes come from the last scan, not from the car now."

    private const val NAME_THE_LAST_SCAN = "Say that they come from the last scan whenever you name one or say what it means."

    private const val NONE_IN_THE_LAST_SCAN = "Say \"your last scan showed none\", never that no codes are stored right now."

    private const val MAKER_CODE =
        "A maker-specific code is not in the app's generic list: name the car's make and say what that code most likely means " +
            "on it, from what you know of that maker's codes, as your best knowledge of the maker's code, not a checked meaning, and " +
            "suggest a scan tool that reads maker codes, or a dealer, to confirm. If you do not know it for this make, say so and give " +
            "the group its number puts it in; never invent a reading."

    private const val MAKER_LIST =
        "A meaning marked \"from a public list\" comes from a free public list of maker codes, not the maker's manual: give it as " +
            "the likely meaning, and suggest a dealer or a scan tool that reads maker codes to confirm."

    private const val MAKER_BULLETIN =
        "A meaning marked \"named in a BMW bulletin\" comes from the maker's own service bulletin, so give it as the maker's " +
            "meaning, say what the bulletin found, and suggest a BMW dealer check the car for that bulletin."

    fun noteOn(source: MeaningSource): String? = when (source) {
        MeaningSource.Generic -> null
        MeaningSource.MakerList -> MAKER_LIST
        MeaningSource.MakerUnknown -> MAKER_CODE
        MeaningSource.MakerBulletin -> MAKER_BULLETIN
    }

    fun lines(codes: List<CarCode>?, notRead: List<String>): List<String> = withNotes("- Trouble codes: ${codesSaid(codes)}.", codes, notRead)

    fun lastScanLines(codes: List<CarCode>?, notRead: List<String>, live: Boolean): List<String> = when {
        live || codes == null -> lines(codes, notRead)
        codes.isEmpty() -> withNotes("- Trouble codes in the last scan: none. $FROM_THE_LAST_SCAN $NONE_IN_THE_LAST_SCAN", codes, notRead)
        else -> withNotes("- Trouble codes in the last scan: ${codesSaid(codes)}. $FROM_THE_LAST_SCAN $NAME_THE_LAST_SCAN", codes, notRead)
    }

    private const val PENDING = "pending, not stored: the car has seen it once but has not confirmed it, so it has not turned the light on. " +
        "Call it pending, never stored or set"

    fun codesSaid(codes: List<CarCode>?): String =
        codes?.joinToString("; ", transform = ::codeSaid)?.ifEmpty { "none" } ?: "not read in that scan"

    private fun codeSaid(code: CarCode): String =
        if (code.pendingOnly) "${code.code} (${code.meaning}; $PENDING)" else "${code.code} (${code.meaning})"

    private fun withNotes(codesLine: String, codes: List<CarCode>?, notRead: List<String>): List<String> =
        listOf(codesLine) +
            codes.orEmpty().map(CarCode::source).distinct().sorted().mapNotNull(::noteOn).map { "- $it" } +
            listOfNotNull("- Not read in that scan: ${notRead.joinToString()}.".takeIf { notRead.isNotEmpty() })
}
