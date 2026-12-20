package app.otto.voice

sealed interface BmwEngineCodes {
    data class Read(val codes: List<CarCode>) : BmwEngineCodes

    data class NotRead(val why: String) : BmwEngineCodes
}

internal object BmwCodeFacts {
    private const val WHAT_THEY_ARE =
        "These are BMW's own fault codes from the engine computer, the ones a BMW scanner shows and BMW bulletins name. " +
            "Generic OBD does not show them. Say each as a BMW code, never as a P code."

    fun lines(codes: BmwEngineCodes?): List<String> = when (codes) {
        null -> emptyList()
        is BmwEngineCodes.NotRead -> listOf("- BMW engine computer (DME) codes: not read in that scan, because ${codes.why}.")
        is BmwEngineCodes.Read -> if (codes.codes.isEmpty()) {
            listOf("- BMW engine computer (DME) codes in that scan: none stored.")
        } else {
            listOf("- BMW engine computer (DME) codes in that scan: ${ScanFacts.codesSaid(codes.codes)}. $WHAT_THEY_ARE") +
                codes.codes.map(CarCode::source).distinct().sorted().mapNotNull(ScanFacts::noteOn).map { "- $it" }
        }
    }
}
