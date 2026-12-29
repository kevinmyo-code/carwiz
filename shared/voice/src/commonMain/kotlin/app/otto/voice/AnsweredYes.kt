package app.otto.voice

internal class AnsweredYes(val tool: OttoTool, val question: YesQuestion, val card: CallCard.Report? = null, val run: suspend () -> Settled)

internal class YesQuestion(val asked: String, val unanswered: String, val underWay: String)

internal class Settled(override val result: String, override val line: String, val cleared: ClearedCard? = null, val report: CallCard.Report? = null) : ToolOutcome.Spoken
