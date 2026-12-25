package app.otto.voice

internal sealed interface ReportStep {
    data object None : ReportStep

    data object Summarize : ReportStep

    data class Say(val line: String, val dropped: Boolean = false) : ReportStep

    data class Send(val yes: AnsweredYes) : ReportStep
}
