package app.otto.ui

import app.otto.voice.CallAsk
import app.otto.voice.CallCar

sealed interface HeldStart {
    data object Chat : HeldStart

    data class Spoken(val car: CallCar, val ask: CallAsk?) : HeldStart
}
