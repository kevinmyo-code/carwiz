package app.otto.voice

class FakeDriveHistory(private val recorded: RecordedDrives) : DriveHistoryBook {
    val asked = mutableListOf<Int>()

    override suspend fun lastDays(days: Int): RecordedDrives = recorded.also { asked += days }
}

object NoDriveHistory : DriveHistoryBook {
    override suspend fun lastDays(days: Int): RecordedDrives = error("read_drive_history is not set up in this test")
}
