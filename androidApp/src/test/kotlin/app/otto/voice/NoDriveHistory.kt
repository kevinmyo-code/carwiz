package app.otto.voice

object NoDriveHistory : DriveHistoryBook {
    override suspend fun lastDays(days: Int): RecordedDrives = error("this test reads no drive history")
}
