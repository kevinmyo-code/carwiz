package app.otto.garage

import app.otto.model.CarId

sealed interface ScanUse {
    val target: CarId?

    data class Own(override val target: CarId?) : ScanUse

    data object Guest : ScanUse {
        override val target: CarId? = null
    }
}
