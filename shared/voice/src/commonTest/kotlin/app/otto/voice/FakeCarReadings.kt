package app.otto.voice

class FakeCarReadings(
    private val window: LiveWindow = LiveWindow(secondsIn(0), LiveState.NoAdapter, emptyList()),
    private val frame: StoredFrame = StoredFrame.Unavailable("not set in this test"),
    private val tests: TestResults = TestResults.Unavailable("not set in this test"),
) : CarReadings {
    override fun live(): LiveWindow = window

    override suspend fun freezeFrame(): StoredFrame = frame

    override suspend fun monitorTests(): TestResults = tests
}
