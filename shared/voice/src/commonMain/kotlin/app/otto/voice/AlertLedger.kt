package app.otto.voice

fun interface AlertLedger {
    suspend fun counted(turn: String): AlertTally
}
