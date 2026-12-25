package app.otto.voice

enum class TurnAsker(val apology: ClipKind?, val filler: Boolean) {
    User(ClipKind.Apology, filler = true),
    App(ClipKind.AppTurnApology, filler = true),
    Drive(apology = null, filler = false),
    ;

    companion object {
        fun of(turn: ModelMessage.AppNoticed): TurnAsker = when (turn) {
            ModelMessage.AppNoticed.BluetoothAllowed, ModelMessage.AppNoticed.CarMoved, ModelMessage.AppNoticed.ToolsBack -> App
            is ModelMessage.AppNoticed.Drive -> Drive
        }
    }
}
