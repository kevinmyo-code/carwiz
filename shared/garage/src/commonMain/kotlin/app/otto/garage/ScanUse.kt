package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.SinceClearedAsk

sealed interface ScanUse {
    val target: CarId?
    val sinceCleared: SinceClearedAsk

    data class Own(override val target: CarId?) : ScanUse {
        override val sinceCleared = SinceClearedAsk.Skip
    }

    data class Connect(override val target: CarId?) : ScanUse {
        override val sinceCleared = SinceClearedAsk.Skip
    }

    data class Guest(override val sinceCleared: SinceClearedAsk) : ScanUse {
        override val target: CarId? = null
    }
}
