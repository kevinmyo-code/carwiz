package app.otto.obd

class Car internal constructor(
    private val elm: Elm327,
    val protocol: ObdProtocol?,
)
