package app.otto.ios

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.Units
import app.otto.voice.CarDetailsBook
import app.otto.voice.CarReadings
import app.otto.voice.CarSnapshot
import app.otto.voice.CarTools
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import app.otto.voice.ModelEvent
import app.otto.voice.OttoTool
import app.otto.voice.StoredFrame
import app.otto.voice.TestResults
import kotlin.time.Clock
import kotlin.time.TimeSource

internal class NoAdapterCarTools(private val units: Units) : CarTools {
    override fun car(): CarSnapshot = CarSnapshot.NoCar

    override suspend fun run(call: ModelEvent.ToolCall): String =
        if (call.name == OttoTool.SaveCarDetails.toolName) NOT_SAVED
        else OttoTool.answer(call, NoAdapterReadings, NoGarage, units, Clock.System.now())

    private object NoAdapterReadings : CarReadings {
        override fun live(): LiveWindow = LiveWindow(TimeSource.Monotonic.markNow(), LiveState.NoAdapter, emptyList())

        override suspend fun freezeFrame(): StoredFrame = StoredFrame.Unavailable(NO_ADAPTER)

        override suspend fun monitorTests(): TestResults = TestResults.Unavailable(NO_ADAPTER)
    }

    private object NoGarage : CarDetailsBook {
        override suspend fun lastOdometer(): OdometerReading? = null

        override suspend fun save(details: CarDetails, odometer: Miles?, notKnown: Set<CriticalDetail>): Nothing =
            error(NOT_SAVED)
    }

    private companion object {
        const val NO_ADAPTER = "this iPhone build has no adapter connection yet"
        const val NOT_SAVED = "Not saved: this iPhone build cannot store car details yet."
    }
}
