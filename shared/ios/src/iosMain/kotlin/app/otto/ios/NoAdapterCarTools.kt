package app.otto.ios

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.voice.AdapterAfterGuest
import app.otto.voice.AdapterSeen
import app.otto.voice.AdapterSetup
import app.otto.voice.CarDetailsBook
import app.otto.voice.CarReadings
import app.otto.voice.CarSnapshot
import app.otto.voice.CarTools
import app.otto.voice.GuestChecklist
import app.otto.voice.GuestRead
import app.otto.voice.GuestReads
import app.otto.voice.KnownIssues
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import app.otto.voice.MaintenanceBook
import app.otto.voice.ModelEvent
import app.otto.voice.OttoTool
import app.otto.voice.PortLocation
import app.otto.voice.PortLocations
import app.otto.voice.SetupResult
import app.otto.voice.SetupStop
import app.otto.voice.StoredFrame
import app.otto.voice.TestResults
import app.otto.voice.ToolAnswer
import app.otto.voice.ToolPorts
import kotlin.time.Clock
import kotlin.time.TimeSource
import kotlinx.datetime.TimeZone

internal class NoAdapterCarTools(private val units: Units) : CarTools {
    override fun car(): CarSnapshot = CarSnapshot.NoCar

    override fun adapter(): AdapterSeen = AdapterSeen.Unknown

    override fun live(): LiveWindow = NoAdapterReadings.live()

    override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer =
        if (call.name in SAVING_TOOLS) ToolAnswer.Told(NOT_SAVED)
        else OttoTool.answer(call, ToolPorts(NoAdapterReadings, NoGarage, NoGarage, NoAdapterSetup, NoPortTable, issues) { CarSnapshot.NoCar }, units, Clock.System.now(), TimeZone.currentSystemDefault())

    override suspend fun quickCheckOffered() {
        NoGarage.quickCheckOffered()
    }

    private object NoAdapterReadings : CarReadings {
        override fun live(): LiveWindow = LiveWindow(TimeSource.Monotonic.markNow(), LiveState.NoAdapter, emptyList())

        override suspend fun freezeFrame(): StoredFrame = StoredFrame.Unavailable(NO_ADAPTER)

        override suspend fun monitorTests(): TestResults = TestResults.Unavailable(NO_ADAPTER)
    }

    private object NoGarage : CarDetailsBook, MaintenanceBook {
        override suspend fun lastOdometer(): OdometerReading? = null

        override suspend fun save(details: CarDetails, odometer: Miles?, notKnown: Set<CriticalDetail>): Nothing =
            error(NOT_SAVED)

        override suspend fun log(entry: ServiceEntry): Nothing = error(NOT_SAVED)

        override suspend fun notKnown(item: ServiceItem): Nothing = error(NOT_SAVED)

        override suspend fun quickCheckOffered(): Nothing = error(NOT_SAVED)
    }

    private object NoAdapterSetup : AdapterSetup {
        override suspend fun connect(): SetupResult = SetupResult.Stopped(SetupStop.NoAdapterLinkOnThisPhone)
    }

    private object NoPortTable : PortLocations {
        override fun find(make: String, model: String, year: Int): PortLocation = PortLocation.NotInTable
    }

    companion object {
        val noGuestReads = object : GuestReads {
            override suspend fun read(checklist: GuestChecklist): GuestRead = GuestRead.Stopped(SetupStop.NoAdapterLinkOnThisPhone)

            override suspend fun movedToGuest() = Unit

            override suspend fun movedToOwnCar(): AdapterAfterGuest = AdapterAfterGuest.Free
        }

        private const val NO_ADAPTER = "this iPhone build has no adapter connection yet"
        private val SAVING_TOOLS = setOf(OttoTool.SaveCarDetails.toolName, OttoTool.LogService.toolName)
        private const val NOT_SAVED = "Not saved: this iPhone build cannot store car details yet."
    }
}
