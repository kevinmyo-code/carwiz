package app.otto.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.AdapterLamp
import app.otto.cartools.BluetoothRequest
import app.otto.cartools.callCar
import app.otto.cartools.guestScan
import app.otto.garage.AdapterRadio
import app.otto.garage.Connection
import app.otto.garage.Garage
import app.otto.garage.GarageStore
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.RadioReadiness
import app.otto.garage.SavedGarage
import app.otto.garage.ScanState
import app.otto.garage.Scanning
import app.otto.garage.SetAside
import app.otto.garage.TextFile
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.obd.AdapterProfile
import app.otto.obd.ByteLink
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import app.otto.obd.ScanOutcome
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallAudio
import app.otto.voice.CallCar
import app.otto.voice.CallLog
import app.otto.voice.CurrentCall
import app.otto.voice.GuestCar
import app.otto.voice.GuestReason
import app.otto.voice.Microphone
import app.otto.voice.NoAdapterSetup
import app.otto.voice.NoKnowledge
import app.otto.voice.OttoCall
import app.otto.voice.SetupRetry
import app.otto.voice.VoiceLog
import app.otto.voice.check.CarChecker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GuestCallStartTest {
    @get:Rule
    val compose = createComposeRule()

    private val pacifica = CarDetails("Chrysler", "Pacifica", 2019, null, null)
    private val file = MemoryText()
    private val garage = SavedGarage(GarageStore(file, SetAside { }))
    private val started = mutableListOf<CallCar>()
    private val current = CurrentCall(
        MainScope(),
        newCall = { mode, car -> started += car; callOn(mode, car) },
        log = VoiceLog {},
        forgetLeftoverShot = {},
        keep = {},
        now = { Instant.DISTANT_PAST },
    )
    private val calls = CallViewModel(current, BluetoothRequest(), SetupRetry(NoAdapterSetup), VoiceLog {})
    private val checker = CarChecker(MainScope(), noGuestReads, NoKnowledge, VoiceLog {})
    private val scanning = Scanning(
        NoRadio,
        garage,
        now = { Instant.parse("2026-12-14T15:00:00Z") },
        newId = { CarId("new") },
        read = { _, _, _ -> Connection.Open(ScanOutcome.Scanned(AdapterProfile(identity = "ELM327 v2.1", stnIdentity = null, replies = emptyMap()), friendsScan)) },
        readOpenLink = { _, _ -> error("no refresh in this test") },
        decodeVin = { VinDecode.Decoded(pacifica, emptySet()) },
    )

    @Test
    fun notMineStartsACallOnAGuestCarThatHoldsTheScanAndSavesNothing() {
        runBlocking {
            garage.update { it.add(CarId("accord"), "Accord") }
            scanning.read(NearbyAdapter("00:11", "OBDLink CX"), target = null)
        }
        val offer = assertIs<ScanState.NewCar>(scanning.state.value)
        val before = file.text
        compose.setContent {
            OttoTheme(dark = false) {
                NewCarSheet(
                    offer.vin,
                    offer.couldBe,
                    onClaim = {},
                    onAdd = {},
                    onJustCheck = { MainScope().launch { scanning.notMine()?.let { calls.start(AudioMode.ChatOnly, CallCar.Guest(checker.startWith(guestScan(it.scan, it.decode, Units.UsCustomary)))) } } },
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("Not mine, just check it").performScrollTo().performClick()
        compose.waitForIdle()
        val guest = assertIs<CallCar.Guest>(started.single()).car
        assertEquals(listOf("P0300"), guest.scan?.codes?.map { it.code })
        assertEquals(pacifica, guest.details)
        assertEquals("2019 Chrysler Pacifica (guest car)", current.call.value?.car)
        assertEquals(ScanState.Idle, scanning.state.value)
        assertEquals(before, file.text)
        current.close()
    }

    @Test
    fun anotherCarPickedInTheGarageShowsOnHomeAndCallOttoStartsOnAGuestCarWithNoDetailsAndSavesNothing() {
        runBlocking { garage.update { it.add(CarId("accord"), "Accord") } }
        val before = file.text
        showGarageThenHome()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Not my car"))
        compose.onNodeWithText("Not my car").performClick()
        compose.onNodeWithText("Not in your garage. Otto saves nothing about it.").assertExists()
        compose.onNodeWithText("About Accord").assertDoesNotExist()
        compose.onNodeWithText("Call Otto").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(GuestCar(CarDetails.None, GuestReason.Other), assertIs<CallCar.Guest>(started.single()).car)
        assertEquals(before, file.text)
        current.close()
    }

    @Test
    fun aGarageCarPickedAfterAnotherCarSwitchesHomeAndCallOttoBackToTheGarageCar() {
        runBlocking { garage.update { it.add(CarId("accord"), "Accord").selectAnotherCar() } }
        showGarageThenHome()
        compose.onNodeWithContentDescription("Open Accord").performClick()
        compose.onNodeWithText("About Accord").assertExists()
        compose.onNodeWithText("Not in your garage. Otto saves nothing about it.").assertDoesNotExist()
        compose.onNodeWithText("Call Otto").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(CallCar.Garage, started.single())
        current.close()
    }

    private fun showGarageThenHome() {
        var home by mutableStateOf(false)
        val pick = { change: (Garage) -> Garage ->
            runBlocking { garage.update(change) }
            home = true
        }
        compose.setContent {
            OttoTheme(dark = false) {
                val shown = garage.garage.collectAsState().value ?: return@OttoTheme
                if (home) {
                    HomeScreen(
                        cars = shown.cars,
                        car = shown.homeCar(checker.state.collectAsState().value),
                        units = Units.UsCustomary,
                        callLive = false,
                        picks = CarPicks(onPick = {}, onAnotherCar = {}, onAddCar = {}),
                        adapter = AdapterLamp.NoAdapter,
                        scan = ScanState.Idle,
                        checkActions = noCheckActions,
                        rateAsk = null,
                        onRate = { _, _ -> },
                        onBuildOfferClosed = {},
                        onCall = { calls.start(AudioMode.ChatOnly, shown.callCar(checker.guest)) },
                        onGo = {},
                        onShown = {},
                    )
                } else {
                    GarageScreen(
                        garage = shown,
                        photos = emptyMap(),
                        link = LinkState.Idle,
                        held = null,
                        scan = ScanState.Idle,
                        scanActions = ScanActions({}, {}, {}, {}, {}),
                        callLive = false,
                        synced = false,
                        onSelect = { id -> pick { it.select(id) } },
                        onOpen = {},
                        onEditDetails = {},
                        onAnotherCar = { pick(Garage::selectAnotherCar) },
                        onDelete = {},
                        onAdd = {},
                        onShareLog = {},
                        onDisconnect = {},
                        onOpenAdapter = {},
                        onBack = {},
                    )
                }
            }
        }
    }

    private fun callOn(mode: AudioMode, car: CallCar) = OttoCall(
        mode,
        CallAudio(Microphone { emptyFlow() }, RecordingSpeaker(), RecordingRouting()),
        fakeVendors(),
        oneClipEach(),
        carTools(),
        noGuestReads,
        NoKnowledge,
        rememberNothing,
        CallLog(VoiceLog {}),
        { TimeZone.UTC },
        start = car,
    )

    private class MemoryText(var text: String? = null) : TextFile {
        override suspend fun read(): String? = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }

    private object NoRadio : AdapterRadio {
        override fun readiness(): RadioReadiness = RadioReadiness.Ready

        override fun sightings(): Flow<NearbyAdapter> = emptyFlow()

        override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> = error("the scan is scripted")
    }

    private companion object {
        val friendsScan = CarScan(
            Reading.Read(Vin.parse("2C4RC1BG0KR000001")!!),
            Reading.Read(listOf(DtcCode.parse("P0300")!!)),
            Reading.Read(emptyList()),
            Reading.Read(emptyList()),
            Reading.NotRead.NoData,
            odometer = null,
        )
    }
}
