package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performScrollToNode
import app.otto.cartools.CodeFactsShown
import app.otto.cartools.GarageLeakMaps
import app.otto.cartools.frameFor
import app.otto.garage.AdapterLamp
import app.otto.garage.CallLive
import app.otto.garage.ClearEnd
import app.otto.garage.CodeClear
import app.otto.garage.Diagnosis
import app.otto.garage.DiagnosisState
import app.otto.garage.LiveBoard
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.garage.MaintenanceLog
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.garage.ScanState
import app.otto.garage.playbook.TrimFinding
import app.otto.model.CarDetails
import app.otto.model.DoneWhen
import app.otto.model.Engine
import app.otto.model.EntryDetails
import app.otto.model.EntrySource
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.obd.CodeKind
import app.otto.obd.LivePid
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Readiness
import app.otto.obd.Reading
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import app.otto.voice.Amount
import app.otto.voice.AudioMode
import app.otto.voice.BankVerdict
import app.otto.voice.CallCard
import app.otto.voice.CallState
import app.otto.voice.CardDeck
import app.otto.voice.FrameValue
import app.otto.voice.GaugeReading
import app.otto.voice.GuidedTest
import app.otto.voice.Measured
import app.otto.voice.StoredFrame
import app.otto.voice.TestRun
import app.otto.voice.TestStep
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h880dp-420dpi")
class StoreShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val now = Clock.System.now()
    private val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    private val details = CarDetails("Jeep", "Cherokee", 1998, Engine.Combustion(4.0, 6), Fuel.Gasoline)
    private val leanMeaning = "System Too Lean Bank 1"

    private val leanFrame = leanFrame(
        LivePid.LongTermFuelTrimBank1 to Reading.Read(16.4),
        LivePid.ShortTermFuelTrimBank1 to Reading.Read(6.3),
        LivePid.CoolantTemperature to Reading.Read(91.0),
        LivePid.EngineSpeed to Reading.Read(688.0),
        LivePid.EngineLoad to Reading.Read(22.0),
        LivePid.IntakeAirTemperature to Reading.Read(33.0),
        LivePid.VehicleSpeed to Reading.Read(0.0),
    )

    private val ready = Monitor.entries.take(7).associateWith { MonitorState.Complete }
    private val lean = reads(stored = codes("P0171")).copy(readiness = Reading.Read(Readiness(true, 1, ready))).saving(leanFrame)
    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(today.minus(DatePeriod(days = 96))), Miles(142_310), EntrySource.App, cost(5_800))
    private val tires = ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.On(today.minus(DatePeriod(days = 41))), Miles(143_020), EntrySource.App, cost(3_000))
    private val hose = ServiceEntry(checkNotNull(ServiceWork.Described.of("Replaced the crankcase vent hose")), DoneWhen.On(today), Miles(143_870), EntrySource.Call, cost(2_400))

    private val cherokee = SavedCar(car("Cherokee").id, "Cherokee", Vin.parse("1J4FT68S9WL271828"), listOf(Scan(now - 5.minutes, lean)))
        .copy(told = details, maintenance = MaintenanceLog(listOf(oil, tires)), diagnoses = listOf(Diagnosis(now - 2.minutes, null, setOf(leanCode), listOf(RepairKind.VacuumLeak, RepairKind.MafSensor), DiagnosisState.Open)))
        .drivenTo(143_870)

    private val fixed = cherokee.copy(
        scans = listOf(Scan(now - 1.days, lean), Scan(now - 2.minutes, reads())),
        maintenance = MaintenanceLog(listOf(oil, tires, hose)),
        clears = listOf(CodeClear(now, listOf(leanCode), ClearEnd.Cleared, Miles(143_870))),
        diagnoses = emptyList(),
    )

    private val warm = TestStep.WarmUp(Amount(158.0, "°F", 0))
    private val idle = TestStep.Idle(belowRpm = 1000, seconds = 10)
    private val hold = TestStep.ParkedRev(fromRpm = 2200, toRpm = 2800, seconds = 10)
    private val code = CallCard.TroubleCode("P0171", leanMeaning)

    private fun cost(cents: Long) = EntryDetails(cost = Money.ofCents(cents))

    private fun trims(run: TestRun) = CallCard.GuidedTest("P0171", GuidedTest("fuel trims at idle and at a parked rpm hold", listOf(warm, idle, hold), run))

    private fun shot(name: String, scrolledTo: String? = null, screen: @Composable () -> Unit) {
        compose.setContent {
            OttoTheme(false) {
                CompositionLocalProvider(LocalReducedMotion provides true) { screen() }
            }
        }
        scrolledTo?.let { compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(it)) }
        compose.activity.screen("store-$name").assertShows(OttoColors.Light.card)
    }

    private val page @Composable get() = Modifier.fillMaxSize().background(OttoTheme.colors.page)

    @Composable
    private fun Home(shown: SavedCar) = HomeScreen(
        cars = listOf(shown),
        car = HomeCar.Own(shown),
        units = Units.UsCustomary,
        callLive = false,
        picks = CarPicks(onPick = {}, onAnotherCar = {}, onAddCar = {}),
        adapter = AdapterLamp.Connected,
        scan = ScanState.Idle,
        checkActions = noCheckActions,
        rateAsk = null,
        onRate = { _, _ -> },
        onBuildOfferClosed = {},
        onCall = {},
        onGo = {},
        onShown = {},
        modifier = page,
    )

    @Composable
    private fun Call(state: CallState, time: String, vararg cards: CallCard) = CallScreen(
        state = CallScreenState(state, emptyList(), AudioMode.Speaker, length = { 84.seconds }, deck = cards.fold(CardDeck.Empty, CardDeck::showing)),
        onType = {},
        onSwitch = {},
        onHangUp = {},
        carName = "Cherokee",
        callTime = { time },
        photoButton = { PhotoButton(onCamera = {}, onGallery = {}) },
        modifier = Modifier.fillMaxSize(),
    )

    @Test @Config(qualifiers = "w412dp-h640dp-420dpi")
    fun homeInTrouble() = shot("home-trouble") { Home(cherokee) }

    @Test @Config(qualifiers = "w412dp-h640dp-420dpi")
    fun homeAfterTheFix() = shot("home-clear") { Home(fixed) }

    @Test fun homeAfterTheFixForTheWebsite() = shot("home-clear-tall") { Home(fixed) }

    @Test fun callNamingTheCode() = shot("call-code") { Call(CallState.Speaking, "0:21", code) }

    @Test fun callWithTheWordsShown() = shot("call-words") {
        CallScreen(
            state = CallScreenState(
                CallState.Speaking,
                listOf(
                    TranscriptLine(Who.User, "My check engine light came on. What's going on with the car?"),
                    TranscriptLine(Who.Otto, "Your check engine light is on with code P0171. System too lean, bank 1."),
                    TranscriptLine(Who.User, "What was it doing when that happened?"),
                    TranscriptLine(Who.Otto, "When the code set, the engine was idling at 688 rpm."),
                ),
                AudioMode.Speaker,
                length = { 47.seconds },
                chatOpen = true,
            ),
            onType = {},
            onSwitch = {},
            onHangUp = {},
            carName = "Cherokee",
            callTime = { "0:47" },
            photoButton = { PhotoButton(onCamera = {}, onGallery = {}) },
            modifier = Modifier.fillMaxSize(),
        )
    }

    @Test fun callReadingTheFreezeFrame() = shot("call-freeze-frame") {
        val saved = StoredFrame.Frame(
            "P0171",
            leanMeaning,
            listOf(
                FrameValue("engine speed", "rpm", 0, Measured.Value(688.0)),
                FrameValue("vehicle speed", "mph", 0, Measured.Value(0.0)),
                FrameValue("engine load", "%", 1, Measured.Value(22.0)),
                FrameValue("coolant temperature", "°F", 0, Measured.Value(196.0)),
                FrameValue("short term fuel trim bank 1", "%", 1, Measured.Value(6.3)),
                FrameValue("long term fuel trim bank 1", "%", 1, Measured.Value(16.4)),
            ),
            emptyList(),
        )
        Call(CallState.Speaking, "0:47", code, CallCard.FreezeFrame(saved))
    }

    @Test fun callAskingForTheHold() = shot("call-test") { Call(CallState.Speaking, "1:24", code, trims(TestRun.StepsLeft(listOf(hold)))) }

    @Test fun callWatchingTheRevs() = shot("call-gauge") {
        Call(CallState.Listening, "1:36", code, trims(TestRun.StepsLeft(listOf(hold))), CallCard.Gauge("engine speed", GaugeReading.Read("2508", "rpm", "676", "2512", 0.98)))
    }

    @Test fun callGivingTheVerdict() = shot("call-verdict") {
        Call(CallState.Speaking, "1:52", code, trims(TestRun.Verdict(listOf(BankVerdict(1, TrimFinding.VacuumLeak.said, emptyList())))))
    }

    @Test fun callShowingWhereToLook() = shot("call-leak-map") {
        Call(CallState.Speaking, "2:10", code, CallCard.LeakHunt(GarageLeakMaps.of(details)))
    }

    @Test fun carWithOttosTake() = shot("car-take") {
        CarDashboard(
            car = cherokee,
            picked = true,
            openIssues = emptyList(),
            photo = null,
            photoActions = CarPhotoActions({}, {}, {}, {}),
            units = Units.UsCustomary,
            scan = ScanState.Idle,
            scanActions = ScanActions({}, {}, {}, {}, {}),
            callLive = false,
            onBack = {},
            onSwitch = {},
            onRename = {},
            vinActions = noVinTyped,
            sheetActions = noSheetGiven,
            onMaintenance = {},
            onCall = {},
            onAsk = {},
            onRepairAnswer = { _, _ -> },
            onLiveData = {},
            onCodes = {},
            onHealthHistory = {},
            onShareScan = {},
            onDriveHistory = {},
            onGuides = {},
            onCheck = {},
            onEditDetails = {},
            onOpenCode = {},
            modifier = page,
        )
    }

    @Test fun freezeFrame() = shot("freeze-frame", scrolledTo = "Engine speed") {
        TroubleCodeScreen(leanCode, details.make, setOf(CodeKind.Stored), CodeFactsShown.Shown(checkedFacts(leanCode, details)), cherokee.frameFor(leanCode, Units.UsCustomary), null, onDeeperLook = {}, onBack = {}, page)
    }

    @Test fun logbookAfterTheFix() = shot("logbook") {
        LogbookScreen(fixed, Units.UsCustomary, onLog = {}, onOpen = {}, onShare = {}, onBack = {}, modifier = page)
    }

    @Test fun liveDataAcrossTheHold() = shot("live-data") {
        LiveDataScreen(board = holdBoard(), focus = LivePid.EngineSpeed, paused = false, onFocus = {}, onPause = {}, onBack = {}, modifier = page)
    }

    private fun holdBoard(): LiveBoard {
        val clock = TestTimeSource()
        val start = clock.markNow()
        val held = 200..240
        fun lift(second: Int) = when {
            second in held -> 1.0
            second in 190..<200 -> (second - 190) / 10.0
            second in 241..250 -> (250 - second) / 10.0
            else -> 0.0
        }
        fun trace(value: (Int) -> Double) = (0 until 5.minutes.inWholeSeconds.toInt()).map { LiveSample(start + it.seconds, Reading.Read(value(it))) }
        val samples = mapOf(
            LivePid.EngineSpeed to trace { 684 + 8 * sin(it / 3.0) + 1820 * lift(it) },
            LivePid.CoolantTemperature to trace { 93 + sin(it / 40.0) },
            LivePid.LongTermFuelTrimBank1 to trace { 16.4 - 10.9 * lift(it) },
            LivePid.ShortTermFuelTrimBank1 to trace { 3.9 + 1.4 * sin(it / (2 * PI)) - 5.9 * lift(it) },
            LivePid.IntakeAirTemperature to trace { 30 + sin(it / 30.0) },
            LivePid.EngineLoad to trace { 21 + sin(it / 5.0) + 5 * lift(it) },
            LivePid.ControlModuleVoltage to trace { 14.1 + 0.05 * sin(it / 9.0) },
        )
        return LiveBoard.of(CallLive(LiveStatus.Sampling(samples.keys), samples), start + 5.minutes, Units.UsCustomary)
    }
}
