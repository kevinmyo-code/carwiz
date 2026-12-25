package app.otto.voice

internal sealed interface DueNotice {
    val turn: ModelMessage.AppNoticed

    data object Bluetooth : DueNotice {
        override val turn = ModelMessage.AppNoticed.BluetoothAllowed
    }

    data object CarMoved : DueNotice {
        override val turn = ModelMessage.AppNoticed.CarMoved
    }

    data object ToolsBack : DueNotice {
        override val turn = ModelMessage.AppNoticed.ToolsBack
    }
}
