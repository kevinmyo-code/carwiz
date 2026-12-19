package app.otto.gemini

import app.otto.voice.ModelMessage

data class GeminiTurn(val id: String, val kind: Kind = Kind.User) {
    enum class Kind {
        User,
        Alert,
        Distil,
        ;

        companion object {
            fun of(turn: ModelMessage.FromUser?): Kind = when (turn) {
                is ModelMessage.AppNoticed.Drive -> Alert
                ModelMessage.AppNoticed.BluetoothAllowed, ModelMessage.AppNoticed.ToolsBack, is ModelMessage.UserSaid, is ModelMessage.UserShowed, null -> User
            }
        }
    }
}
