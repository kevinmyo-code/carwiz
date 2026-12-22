package app.otto.sync

internal sealed interface RoundEnd {
    data object InStep : RoundEnd

    data object AnotherAccount : RoundEnd

    data object Full : RoundEnd

    data object NotSetUp : RoundEnd

    data object SignedOut : RoundEnd

    data object WrongKey : RoundEnd

    data class StartOver(val refused: SyncMarks?) : RoundEnd

    data class Failed(val why: String) : RoundEnd
}

internal inline fun <T> SyncAnswer<T>.orEnd(marks: SyncMarks?, end: (RoundEnd) -> Nothing): T = when (this) {
    is SyncAnswer.Done -> value
    SyncAnswer.Behind -> end(RoundEnd.Failed("the backend answered behind to a request that sends nothing"))
    SyncAnswer.StartOver -> end(RoundEnd.StartOver(marks))
    SyncAnswer.SignedOut -> end(RoundEnd.SignedOut)
    SyncAnswer.Full -> end(RoundEnd.Full)
    SyncAnswer.NotSetUp -> end(RoundEnd.NotSetUp)
    is SyncAnswer.Failed -> end(RoundEnd.Failed(why))
}

internal fun outcome(end: RoundEnd): String = when (end) {
    RoundEnd.InStep -> "in_step"
    RoundEnd.AnotherAccount -> "another_account"
    RoundEnd.Full -> "full"
    RoundEnd.NotSetUp -> "not_set_up"
    RoundEnd.SignedOut -> "signed_out"
    RoundEnd.WrongKey -> "wrong_key"
    is RoundEnd.StartOver -> "start_over"
    is RoundEnd.Failed -> "failed why=\"${end.why}\""
}

internal val NOT_READ = RoundEnd.Failed("the store could not be read")

internal val NOT_SAVED = RoundEnd.Failed("the store could not be saved")
