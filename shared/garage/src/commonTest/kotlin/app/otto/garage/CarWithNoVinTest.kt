package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import app.otto.obd.SinceClearedAsk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CarWithNoVinTest {
    private val dongle = NearbyAdapter("00:11", "OBDII")
    private val wagon = CarId("wagon")
    private val van = CarId("van")
    private val parked = healthyCar + mapOf("0100" to "4100BFBFA813", "0902" to "NO DATA", "03" to P0133, "0105" to "410587", "010D" to "410D00", "04" to "44")
    private val keyOff = parked + listOf("0100", "0902", "03", "07", "0A", "0101").associateWith { "UNABLE TO CONNECT" }
    private val radio = FakeRadio().apply { replies = parked }
    private val garageFile = MemoryFile()
    private val holdFile = MemoryFile()
    private val driveFiles = MemoryDriveFiles()
    private val callUp = MutableStateFlow(false)
    private var process: Job? = null
    private var saved = garage()

    private fun garage() = SavedGarage(GarageStore(garageFile, KeptCopies()))

    private suspend fun TestScope.started(): CarWatch {
        process?.cancelAndJoin()
        val running = Job(backgroundScope.coroutineContext[Job]).also { process = it }
        saved = garage()
        val watch = carWatch(radio, saved, callUp, appShown = MutableStateFlow(true), holdFile = holdFile, driveFiles = driveFiles, scope = backgroundScope + running)
        advanceTimeBy(10.seconds)
        return watch
    }

    private suspend fun TestScope.startedAndScanned(typedVin: Vin? = null): CarWatch {
        val watch = started()
        saved.update { it.add(wagon, "Old wagon", typedVin) }
        assertIs<ReadEnd.Filed>(watch.scanning.read(dongle, target = wagon))
        runCurrent()
        return watch
    }

    private suspend fun TestScope.restartedAfterAScan(): CarWatch {
        startedAndScanned()
        return started().also { assertEquals(LinkState.Connected(dongle), it.state.value) }
    }

    private fun carAnswers(replies: Map<String, String>) {
        radio.replies = replies
        radio.links.last().replies = replies
    }

    private fun nextLinkFinds(replies: Map<String, String>) {
        radio.replies = replies
    }

    private suspend fun storedCodes(car: CarId): List<Reading<List<DtcCode>>> = saved.load().car(car)!!.scans.map { it.reads.stored }

    @Test
    fun scanNowAfterARestartFilesOnTheCar() = runTest {
        val page = restartedAfterAScan().codesPage(wagon, backgroundScope)
        page.scan()
        advanceTimeBy(5.seconds)
        assertEquals(CodesStep.Idle, page.step.value)
        assertEquals(listOf(codes("P0133"), codes("P0133")), storedCodes(wagon))
    }

    @Test
    fun aClearAfterARestartTakesTheClearedCodeOffTheCar() = runTest {
        radio.afterSent = mapOf("04" to mapOf("03" to "4300"))
        val page = restartedAfterAScan().codesPage(wagon, backgroundScope)
        page.askToClear()
        advanceTimeBy(5.seconds)
        page.confirm()
        advanceTimeBy(5.seconds)
        assertEquals(ClearEnd.Cleared, assertIs<CodesStep.Ended>(page.step.value).clear.end)
        assertEquals(codes(), storedCodes(wagon).last())
    }

    @Test
    fun theTimedScanAfterARestartFilesANewCode() = runTest {
        restartedAfterAScan()
        carAnswers(parked + ("03" to P0133_AND_P0301))
        advanceTimeBy(6.minutes)
        assertEquals(codes("P0133", "P0301"), storedCodes(wagon).last())
    }

    @Test
    fun aDriveAfterARestartIsSaved() = runTest {
        radio.replies = parked + ("010D" to "410D3C")
        restartedAfterAScan()
        val before = driveFiles.texts.size
        advanceTimeBy(20.minutes)
        assertEquals(before + 1, driveFiles.texts.size)
    }

    @Test
    fun thePickedCarTakesTheScansAfterARestartWhenNeitherCarGivesItsVin() = runTest {
        startedAndScanned()
        saved.update { it.add(van, "Van") }
        started()
        carAnswers(parked + ("03" to P0133_AND_P0301))
        advanceTimeBy(6.minutes)
        assertEquals(codes("P0133", "P0301"), storedCodes(van).last())
        assertEquals(listOf(codes("P0133")), storedCodes(wagon))
    }

    @Test
    fun aDongleMovedFromACarThatGivesItsVinFilesOnTheSelectedCarAfterARestart() = runTest {
        val sedan = CarId("sedan")
        radio.replies = parked + vinReply(civicVin)
        val watch = started()
        saved.update { it.add(sedan, "Sedan", civicVin).add(wagon, "Old wagon") }
        assertIs<ReadEnd.Filed>(watch.scanning.read(dongle, target = sedan))
        saved.update { it.select(wagon) }
        radio.replies = parked + ("03" to P0301)
        started()
        advanceTimeBy(6.minutes)
        assertEquals(listOf(codes("P0301")), storedCodes(wagon))
        assertEquals(listOf(codes("P0133")), storedCodes(sedan))
    }

    @Test
    fun aCarWithATypedVinThatItsScansNeverReadKeepsItsScansAfterARestart() = runTest {
        startedAndScanned(typedVin = civicVin)
        started()
        carAnswers(parked + ("03" to P0133_AND_P0301))
        advanceTimeBy(6.minutes)
        assertEquals(codes("P0133", "P0301"), storedCodes(wagon).last())
    }

    @Test
    fun aHoldFileThatNamesNoCarFilesOnTheSelectedCar() = runTest {
        saved.update { it.add(wagon, "Old wagon") }
        holdFile.text = """{"address":"00:11","name":"OBDII"}"""
        started()
        advanceTimeBy(6.minutes)
        assertEquals(listOf(codes("P0133")), storedCodes(wagon))
    }

    @Test
    fun aDonglePickedOnTheAdapterScreenFilesOnTheSelectedCar() = runTest {
        val watch = started()
        saved.update { it.add(wagon, "Old wagon") }
        watch.use(dongle)
        assertEquals(listOf(codes("P0133")), storedCodes(wagon))
    }

    @Test
    fun scanNowSaysTheVinWasNotReadWhenOttoCannotTellWhichCarItIs() = runTest {
        val watch = started()
        saved.update { it.add(wagon, "Old wagon", civicVin) }
        nextLinkFinds(parked + vinReply(civicVin))
        watch.scanning.read(dongle, target = wagon)
        nextLinkFinds(parked)
        radio.links.last().drop()
        advanceTimeBy(1.seconds)
        val page = watch.codesPage(wagon, backgroundScope)
        page.scan()
        advanceTimeBy(5.seconds)
        assertEquals(CodesStep.ScanFailed(ScanMiss.VinNotRead), page.step.value)
        assertEquals(1, storedCodes(wagon).size)
    }

    @Test
    fun aScanWithTheKeyOffKeepsTheLinkOnTheCar() = runTest {
        val watch = startedAndScanned()
        carAnswers(keyOff)
        assertIs<ReadEnd.Failed>(watch.scanning.read(dongle, target = null))
        carAnswers(parked + ("03" to P0133_AND_P0301))
        advanceTimeBy(6.minutes)
        assertEquals(codes("P0133", "P0301"), storedCodes(wagon).last())
    }

    @Test
    fun aScanWithTheKeyOffNamesTheCarForTheScansOnceTheKeyIsOn() = runTest {
        val watch = started()
        saved.update { it.add(wagon, "Old wagon", corollaVin) }
        radio.replies = keyOff
        assertIs<ReadEnd.Failed>(watch.scanning.read(dongle, target = wagon))
        carAnswers(parked)
        advanceTimeBy(6.minutes)
        assertEquals(listOf(codes("P0133")), storedCodes(wagon))
    }

    @Test
    fun theCarTakesItsScansAfterACallAboutAGuestCarAndARestart() = runTest {
        val watch = startedAndScanned()
        callUp.value = true
        saved.update(Garage::selectAnotherCar)
        carAnswers(parked + ("03" to P0301))
        assertIs<ReadEnd.Looked>(watch.scanning.read(dongle, ScanUse.Guest(SinceClearedAsk.Skip)))
        callUp.value = false
        runCurrent()
        radio.replies = parked + ("03" to P0133_AND_P0301)
        started()
        advanceTimeBy(6.minutes)
        assertEquals(listOf(codes("P0133"), codes("P0133", "P0301")), storedCodes(wagon))
    }

    private companion object {
        const val P0133 = "43010133"
        const val P0301 = "43010301"
        const val P0133_AND_P0301 = "430201330301"
    }
}
