package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.cartools.GarageMisfireMaps
import app.otto.garage.AdapterLamp
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.garage.ScanState
import app.otto.garage.playbook.MisfireCounts
import app.otto.model.CarDetails
import app.otto.model.CodeHistory
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.InLatestScan
import app.otto.model.ScanHistory
import app.otto.model.Units
import app.otto.obd.CylinderMisfires
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Readiness
import app.otto.obd.Reading
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallCard
import app.otto.voice.CallState
import app.otto.voice.CardDeck
import app.otto.voice.FrameValue
import app.otto.voice.Measured
import app.otto.voice.PastCall
import app.otto.voice.PastLine
import app.otto.voice.StoredFrame
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rUS-w412dp-h880dp-560dpi")
class SiteStoryShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val now = Clock.System.now()
    private val yesterday = now - 1.days
    private val crv = CarDetails("Honda", "CR-V", 2009, Engine.Combustion(2.4, 4), Fuel.Gasoline)
    private val second = code("P0302")
    private val third = code("P0303")
    private val meaning = "Cylinder 2 Misfire Detected"

    private val ready = Monitor.entries.take(7).associateWith { MonitorState.Complete }
    private val misfiring = reads(stored = codes("P0302")).copy(readiness = Reading.Read(Readiness(true, 1, ready)))
    private val inTrouble = SavedCar(car("CR-V").id, "CR-V", null, listOf(Scan(now - 5.minutes, misfiring))).copy(told = crv).drivenTo(118_420)
    private val fixed = inTrouble.copy(scans = listOf(Scan(yesterday, misfiring), Scan(now - 2.minutes, reads())))

    private val troubleCode = CallCard.TroubleCode("P0302", meaning)
    private val whatTheCarSaw = CallCard.FreezeFrame(
        StoredFrame.Frame(
            "P0302",
            meaning,
            listOf(
                FrameValue("engine speed", "rpm", 0, Measured.Value(688.0)),
                FrameValue("vehicle speed", "mph", 0, Measured.Value(0.0)),
                FrameValue("coolant temperature", "°F", 0, Measured.Value(196.0)),
                FrameValue("engine load", "%", 1, Measured.Value(27.8)),
            ),
            emptyList(),
        ),
    )
    private val misfire = misfireCard(second, 2 to 214, ScanHistory.ofOneScan(yesterday, listOf(second)))
    private val moved = misfireCard(
        third,
        3 to 96,
        ScanHistory(
            scans = 2,
            first = yesterday,
            last = now,
            codes = listOf(
                CodeHistory(third, now, now, cameBack = null, InLatestScan.Present),
                CodeHistory(second, yesterday, yesterday, cameBack = null, InLatestScan.NotPresent(now, monitorsReset = true)),
            ),
            odometer = null,
        ),
    )

    private fun code(text: String): DtcCode = checkNotNull(DtcCode.parse(text))

    private fun misfireCard(code: DtcCode, misfiring: Pair<Int, Int>, history: ScanHistory<DtcCode>): CallCard {
        val counts = (1..4).map { CylinderMisfires(it, thisDrive = if (it == misfiring.first) misfiring.second else 0, lastTenAverage = null) }
        return CallCard.Misfire(checkNotNull(GarageMisfireMaps.of(code, crv, MisfireCounts.Reported(counts), history)))
    }

    private fun shot(name: String, drawnIn: Color = OttoColors.Light.card, screen: @Composable () -> Unit) {
        compose.setContent {
            OttoTheme(false) {
                CompositionLocalProvider(LocalReducedMotion provides true) { screen() }
            }
        }
        compose.activity.screen("site-$name").assertShows(drawnIn)
    }

    private fun home(name: String, car: HomeCar) = shot(name) {
        HomeScreen(
            cars = listOf(fixed),
            car = car,
            notMine = null,
            units = Units.UsCustomary,
            callLive = false,
            adapter = AdapterLamp.Connected,
            scan = ScanState.Idle,
            checkActions = noCheckActions,
            rateAsk = null,
            onRate = { _, _ -> },
            onCall = {},
            onBuildOfferClosed = {},
            onGo = {},
            onShown = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
            ownCar = ownCarShown,
        )
    }

    private fun call(name: String, time: String, vararg cards: CallCard, drawnIn: Color = OttoColors.Light.card) = shot(name, drawnIn) {
        CallScreen(
            state = CallScreenState(CallState.Speaking, emptyList(), AudioMode.Speaker, length = { 84.seconds }, deck = cards.fold(CardDeck.Empty, CardDeck::showing)),
            onType = {},
            onSwitch = {},
            onHangUp = {},
            carName = "CR-V",
            callTime = { time },
            photoButton = { PhotoButton(onCamera = {}, onGallery = {}) },
            modifier = Modifier.fillMaxSize(),
        )
    }

    private fun asked(name: String, question: String, answer: String) = shot(name) {
        TranscriptScreen(
            PastCall(now, "CR-V", 24.seconds, listOf(PastLine.Said(Who.User, question, 4.seconds), PastLine.Said(Who.Otto, answer, 7.seconds))),
            callLive = false,
            synced = false,
            onCall = {},
            onDelete = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }

    @Test fun theLightComesOn() = home("light-on", HomeCar.Own(inTrouble))

    @Test fun ottoReadsTheCode() = call("code", "0:12", troubleCode)

    @Test fun ottoReadsWhatTheCarSaw() = call("frame", "0:24", troubleCode, whatTheCarSaw)

    @Test fun ottoShowsWhichCylinder() = call("cylinder", "0:41", troubleCode, whatTheCarSaw, misfire, drawnIn = OttoColors.Light.warning)

    @Test fun ottoSeesTheMisfireMove() = call("moved", "0:14", CallCard.TroubleCode("P0303", "Cylinder 3 Misfire Detected"), moved, drawnIn = OttoColors.Light.warning)

    @Test fun theLightStaysOff() = home("light-off", HomeCar.Own(fixed))

    @Test fun ottoChecksACarForSale() = home("buy-check", HomeCar.Another(checked(scan = clearedRecently)))

    @Test fun ottoLooksUpRecalls() = asked(
        "recalls",
        "Any recalls on this car?",
        "Yes. Honda recalled the airbag inflators on the 2009 CR-V, and a dealer replaces them for free. Not every car is included, so check your VIN.",
    )

    @Test fun ottoChecksForSmog() = asked("emissions", "Will it pass emissions?", "It should. The light is off, there are no codes, and all 7 monitors are ready.")
}
