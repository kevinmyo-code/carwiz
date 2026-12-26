package app.otto.gates

import app.otto.model.UserName
import app.otto.voice.CallCar
import app.otto.voice.ModelMessage
import app.otto.voice.OttoVoice
import app.otto.voice.Recall
import app.otto.voice.SetupResult
import app.otto.voice.SetupStop
import kotlinx.serialization.json.JsonObject

data class GateCase(
    val name: String,
    val car: GateCar,
    val history: List<GateTurn>,
    val ask: GateAsk,
    val turn: List<GateRound.Called>,
    val lookedUp: List<GateCall>,
    val carryOn: GateCarryOn?,
    val recall: Recall,
    val guestRead: GateGuestRead? = null,
    val start: CallCar = CallCar.Garage,
    val opening: List<String> = emptyList(),
    val userName: UserName = UserName.Declined,
    val voice: OttoVoice = OttoVoice.Standard,
)

data class GateTurn(val asked: ModelMessage.FromUser, val rounds: List<GateRound>, val heard: Int? = null)

sealed interface GateRound {
    sealed interface ByModel : GateRound

    data class Said(val text: String) : ByModel

    data class Called(val calls: List<GateCall>) : ByModel

    data class AppSaid(val text: String) : GateRound
}

data class GateCall(val tool: String, val args: JsonObject, val response: String?)

data class GateCarryOn(val stoppedOn: SetupStop, val then: SetupResult)

sealed interface GateAsk {
    val message: ModelMessage.FromUser

    val text: String

    data class Said(override val text: String) : GateAsk {
        override val message get() = ModelMessage.UserSaid(text)
    }

    data object Allowed : GateAsk {
        override val message get() = ModelMessage.AppNoticed.BluetoothAllowed

        override val text get() = message.text
    }

    data class Noticed(override val message: ModelMessage.AppNoticed) : GateAsk {
        override val text get() = message.text
    }
}
