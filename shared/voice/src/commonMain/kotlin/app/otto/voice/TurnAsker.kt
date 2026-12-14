package app.otto.voice

enum class TurnAsker(val apology: ClipKind) {
    User(ClipKind.Apology),
    App(ClipKind.AppTurnApology),
}
