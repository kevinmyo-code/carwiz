package app.otto.obd

private val SPEED_REQUEST = listOf(LIVE_SERVICE, LivePid.VehicleSpeed.pid)

internal suspend fun Elm327.clearIfParked(): ClearReply = alone { send ->
    when (val speed = speedRead(send)) {
        is Reading.NotRead -> ClearReply.SpeedUnknown(speed)
        is Reading.Read if speed.value > 0 -> ClearReply.Moving
        is Reading.Read -> clearSent(send)
    }
}

private suspend fun speedRead(send: HeldSend): Reading<Double> {
    val lines = send(commandFor(SPEED_REQUEST), Elm327.OBD_REPLY) ?: return Reading.NotRead.TimedOut
    return obdReply(lines, SPEED_REQUEST).decode { answers ->
        answers.messages.firstNotNullOfOrNull { LivePid.VehicleSpeed.valueIn(it.drop(SPEED_REQUEST.size)) }
    }
}

private suspend fun clearSent(send: HeldSend): ClearReply = try {
    send(commandFor(listOf(CLEAR_SERVICE)), Elm327.OBD_REPLY)?.let(::clearReply) ?: ClearReply.NotAnswered(Reading.NotRead.TimedOut)
} catch (_: LinkClosedException) {
    ClearReply.NotAnswered(Reading.NotRead.AdapterError("link closed"))
}
