package app.otto.voice

enum class AckSound(val kind: ClipKind, val words: String) {
    MmHm(ClipKind.Ack, "Mm-hm."),
    Mm(ClipKind.Ack, "Mm."),
    UhHuh(ClipKind.Ack, "Uh huh."),
    Yeah(ClipKind.Ack, "Yeah."),
    Gotcha(ClipKind.Ack, "Gotcha."),
    Okay(ClipKind.NotedAck, "Okay."),
    GotIt(ClipKind.NotedAck, "Got it."),
    Right(ClipKind.NotedAck, "Right."),
    Alright(ClipKind.NotedAck, "Alright."),
    Hmm(ClipKind.QuestionAck, "Hmm."),
    So(ClipKind.QuestionAck, "So,"),
    Well(ClipKind.QuestionAck, "Well,"),
    Um(ClipKind.QuestionAck, "Um,"),
    Uh(ClipKind.QuestionAck, "Uh,"),
    OhMan(ClipKind.UpsetAck, "Oh man."),
    Ugh(ClipKind.UpsetAck, "Ugh."),
}
