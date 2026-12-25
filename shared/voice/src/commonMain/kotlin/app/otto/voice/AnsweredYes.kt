package app.otto.voice

internal class AnsweredYes(val asked: String, val checkIn: String, val card: CallCard.Report? = null, val run: suspend () -> Settled)

internal class Settled(val result: String, val line: String, val cleared: ClearedCard? = null, val report: CallCard.Report? = null)
