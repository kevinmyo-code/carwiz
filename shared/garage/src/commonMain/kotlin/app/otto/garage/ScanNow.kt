package app.otto.garage

import app.otto.model.CarId

enum class RefreshAsk { Timer, User }

sealed interface ScanNow {
    data object NoAdapter : ScanNow

    data object NoAnswer : ScanNow

    data object CodesNotRead : ScanNow

    data object NotFiled : ScanNow

    data object VinNotRead : ScanNow

    data class Filed(val car: CarId) : ScanNow
}

internal val ScanNow.carAnswered: Boolean get() = this != ScanNow.NoAdapter && this != ScanNow.NoAnswer
