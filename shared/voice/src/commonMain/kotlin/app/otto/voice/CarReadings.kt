package app.otto.voice

interface CarReadings {
    fun live(): LiveWindow

    suspend fun freezeFrame(): StoredFrame

    suspend fun monitorTests(): TestResults
}
