package app.otto.voice

enum class CardKind(val wire: String) {
    TroubleCode("trouble_code"),
    LiveGauge("live_gauge"),
    ;

    companion object {
        const val KIND_ARGUMENT = "kind"
        const val SUBJECT_ARGUMENT = "subject"

        fun of(wire: String?): CardKind? = entries.firstOrNull { it.wire == wire }

        val parameters: List<ToolParameter> = listOf(
            ToolParameter(KIND_ARGUMENT, ParameterType.OneOf(entries.map { it.wire }), "${TroubleCode.wire} for one of the car's trouble codes, ${LiveGauge.wire} for one live value."),
            ToolParameter(
                SUBJECT_ARGUMENT,
                ParameterType.Text,
                "For ${TroubleCode.wire}, the code as the car facts list it, such as P0420. For ${LiveGauge.wire}, the name of the value as the live data lists it, such as coolant temperature.",
            ),
        )
    }
}
