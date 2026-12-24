package app.otto.graph

import app.otto.garage.Garage
import app.otto.garage.ScanNow
import app.otto.garage.VinDecode
import app.otto.garage.VinDecoder
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.voice.CallCar
import app.otto.voice.CallCarTools
import app.otto.voice.GuestReason
import app.otto.voice.KnowledgeLookup
import app.otto.voice.OttoTool
import app.otto.voice.VehicleKnowledge
import app.otto.voice.VinCheck
import app.otto.voice.check.CarCheck
import app.otto.voice.check.CheckHeadline
import app.otto.voice.check.CheckStep
import app.otto.voice.check.SinceClear
import app.otto.voice.check.VinTrouble
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class CarCheckedOnScreenTest {
    private val gti = CarId("gti")
    private val gtiVin = Vin.parse("2T1BURHE0JC000001")!!
    private val adVin = Vin.parse("1HGCM82633A004352")!!
    private val decoder = VinDecoder { if (it == adVin) VinDecode.Decoded(CarDetails("Honda", "Accord", 2003, null, null), emptySet()) else VinDecode.UnknownVin }
    private val hotDrive = arrayOf("03" to "43010301", "010C" to "410C0BB8", "010D" to "410D28", "0105" to "41059C")

    private suspend fun TestScope.phoneWithNotMyCarPicked(plugged: FakeCar, ownVin: Vin? = gtiVin): CallPhone {
        val phone = CallPhone(this, plugged, decoder, VehicleKnowledge { KnowledgeLookup.NotMatched })
        phone.graph.garage.load()
        phone.graph.garage.update { it.add(gti, "GTI", ownVin).selectAnotherCar() }
        return phone
    }

    private suspend fun TestScope.phoneConnectedToTheUsersCarWithNoVin(): CallPhone {
        val phone = phoneWithNotMyCarPicked(FakeCar(null, *hotDrive), ownVin = null)
        phone.graph.garage.update { it.select(gti) }
        phone.connect()
        phone.wait(1.minutes)
        assertEquals(1, phone.graph.garage.garage.value?.car(gti)?.scans?.size)
        return phone
    }

    private suspend fun CallPhone.checkTheCarInTheAd() {
        graph.garage.update { it.selectAnotherCar() }
        graph.carChecker.type(adVin.value)
        graph.carChecker.lookUp()
        wait(5.seconds)
        graph.carChecker.read()
        wait(30.seconds)
    }

    private fun CallPhone.known() = assertIs<CarCheck.Known>(graph.carChecker.state.value)

    private fun TestScope.makesAlertedOn(phone: CallPhone): List<String?> =
        mutableListOf<String?>().also { makes -> backgroundScope.launch { phone.graph.driveAlerts { _, car, _ -> makes += car?.make }.run() } }

    private suspend fun CallPhone.driveThenUnplug() {
        wait(20.minutes)
        graph.carWatch.disconnect()
        wait(5.seconds)
    }

    private suspend fun TestScope.assertNothingIsFiled(ownVin: Vin?, plugged: FakeCar) {
        val phone = phoneWithNotMyCarPicked(plugged, ownVin)
        val garage = phone.graph.garage.garage.value?.untouched
        val alertedMakes = makesAlertedOn(phone)
        phone.connect()
        phone.graph.carChecker.read()
        phone.wait(30.seconds)
        assertEquals(listOf("P0301"), assertNotNull(phone.known().guest.scan).codes?.map { it.code })
        phone.driveThenUnplug()
        assertEquals(garage, phone.graph.garage.garage.value?.untouched)
        assertEquals(emptyList(), phone.graph.drives.startTimes(gti))
        assertEquals(setOf(null), alertedMakes.toSet())
    }

    @Test
    fun aReadFromTheScreenFilesNothingWhileTheAdapterStaysInTheCarAndItDrives() = runTest {
        assertNothingIsFiled(gtiVin, FakeCar(adVin, *hotDrive))
    }

    @Test
    fun theSameDriveInTheUsersPickedCarIsFiledSoTheTestsAboveCanFail() = runTest {
        val phone = phoneWithNotMyCarPicked(FakeCar(gtiVin, *hotDrive))
        phone.graph.garage.update { it.select(gti).tell(gti, CarDetails("Volkswagen", "GTI", 2018, null, null)) }
        val alertedMakes = makesAlertedOn(phone)
        phone.connect()
        phone.driveThenUnplug()
        assertEquals(setOf<String?>("Volkswagen"), alertedMakes.toSet())
        assertEquals(1, phone.graph.drives.startTimes(gti).size)
        assertEquals(1, phone.graph.garage.garage.value?.car(gti)?.scans?.size)
    }

    @Test
    fun aCarWithNoVinFilesNothingEvenWhenTheUsersCarHasNoneEither() = runTest {
        assertNothingIsFiled(ownVin = null, FakeCar(null, *hotDrive))
    }

    @Test
    fun aCallKnowsTheTypedVinAndTheReadFromTheScreen() = runTest {
        val phone = phoneWithNotMyCarPicked(FakeCar(adVin, *hotDrive))
        phone.graph.carChecker.type(adVin.value)
        phone.graph.carChecker.lookUp()
        phone.connect()
        phone.graph.carChecker.read()
        phone.wait(30.seconds)
        assertEquals(VinCheck.Matches, phone.known().guest.vinCheck)
        phone.call()
        val facts = phone.ask("Is it a good buy?").facts
        assertContains(facts, "a car the user may buy, not in the garage): 2003 Honda Accord")
        assertContains(facts, "P0301")
    }

    @Test
    fun aVinAndAReadFromTheCallShowOnTheScreenAfterIt() = runTest {
        val phone = phoneWithNotMyCarPicked(FakeCar(adVin, *hotDrive))
        phone.connect()
        phone.call()
        phone.toolAnswer(OttoTool.UseAnotherCar, "vin" to adVin.value, "reason" to "buying")
        phone.toolAnswer(OttoTool.ConnectAdapter)
        phone.graph.currentCall.close()
        phone.wait(5.seconds)
        assertEquals(GuestReason.Buying, phone.known().guest.reason)
        assertEquals(VinCheck.Matches, phone.known().guest.vinCheck)
        assertEquals(CallCar.Guest(phone.known().guest), phone.graph.callCar())
    }

    @Test
    fun theUsersOwnCarIsReadIntoTheGarageAndNotIntoTheCheck() = runTest {
        val phone = phoneWithNotMyCarPicked(FakeCar(gtiVin, *hotDrive))
        phone.graph.carChecker.type(gtiVin.value)
        phone.graph.carChecker.lookUp()
        phone.wait(5.seconds)
        assertEquals(VinTrouble.OwnCar(gti, "GTI"), phone.graph.carChecker.state.value.entry?.trouble)
        phone.graph.carChecker.type("")
        phone.connect()
        phone.graph.carChecker.read()
        phone.wait(30.seconds)
        assertIs<CarCheck.Asking>(phone.graph.carChecker.state.value)
        assertEquals(CheckStep.ReadOwnCar(gti, "GTI"), phone.graph.carChecker.state.value.step)
    }

    @Test
    fun aCallAboutAGarageCarLeavesTheCheckAlone() = runTest {
        val phone = phoneWithNotMyCarPicked(FakeCar(gtiVin))
        phone.graph.carChecker.type(adVin.value)
        phone.graph.carChecker.lookUp()
        phone.wait(5.seconds)
        val checked = phone.known()
        phone.graph.garage.update { it.select(gti) }
        phone.call()
        phone.ask("How is my car?")
        assertEquals(checked, phone.known())
    }

    @Test
    fun aCheckOverTheLinkOfTheUsersCarWithNoVinAsksWhichCarTheAdapterIsIn() = runTest {
        val phone = phoneConnectedToTheUsersCarWithNoVin()
        phone.checkTheCarInTheAd()
        assertEquals(CheckStep.LastInOwnCar("GTI"), phone.known().step)
        assertEquals(null, phone.known().guest.scan)
        phone.graph.garage.update { it.select(gti) }
        assertIs<ScanNow.Filed>(phone.graph.carWatch.scanNow(gti))
    }

    @Test
    fun aCheckAfterAScanFromTheUsersCarPageAsksToo() = runTest {
        val phone = phoneConnectedToTheUsersCarWithNoVin()
        assertIs<ScanNow.Filed>(phone.graph.carWatch.scanNow(gti))
        phone.checkTheCarInTheAd()
        assertEquals(CheckStep.LastInOwnCar("GTI"), phone.known().step)
    }

    @Test
    fun aYesReadsTheCarAndDoesNotAskAgain() = runTest {
        val phone = phoneConnectedToTheUsersCarWithNoVin()
        phone.checkTheCarInTheAd()
        repeat(2) {
            phone.graph.carChecker.read()
            phone.wait(30.seconds)
            assertEquals(CheckStep.Waiting, phone.known().step)
            assertEquals(listOf("P0301"), phone.known().guest.scan?.codes?.map { it.code })
        }
    }

    @Test
    fun movingTheAdapterToTheOtherCarAnswersTheQuestion() = runTest {
        val phone = phoneConnectedToTheUsersCarWithNoVin()
        phone.graph.garage.update { it.selectAnotherCar() }
        phone.moveDongleTo(FakeCar(null, "03" to "43010420"))
        phone.checkTheCarInTheAd()
        assertEquals(listOf("P0420"), phone.known().guest.scan?.codes?.map { it.code })
    }

    @Test
    fun aCallAsksWhichCarTheAdapterIsInBeforeItReadsTheGuestCar() = runTest {
        val phone = phoneConnectedToTheUsersCarWithNoVin()
        phone.call()
        phone.toolAnswer(OttoTool.UseAnotherCar, "vin" to adVin.value, "reason" to "buying")
        assertContains(phone.toolAnswer(OttoTool.ConnectAdapter), "last read the user's own GTI")
        assertEquals(null, phone.known().guest.scan)
        assertContains(phone.toolAnswer(OttoTool.ManageCar, "action" to "not_mine"), "the adapter is in the guest car")
        assertContains(phone.toolAnswer(OttoTool.ConnectAdapter), "P0301")
        assertContains(phone.toolAnswer(OttoTool.ManageCar, "action" to "not_mine"), "Nothing was changed")
    }

    private suspend fun TestScope.phoneThatCheckedTheCarInTheAd(): CallPhone {
        val phone = phoneWithNotMyCarPicked(FakeCar(adVin, *hotDrive), ownVin = null)
        phone.connect()
        phone.graph.carChecker.read()
        phone.wait(30.seconds)
        assertEquals(adVin, phone.known().guest.scan?.vin?.vin)
        return phone
    }

    @Test
    fun aCallAboutTheCheckedCarGivesItsLiveValuesWhileTheAdapterIsStillInIt() = runTest {
        val phone = phoneThatCheckedTheCarInTheAd()
        phone.call()
        assertContains(phone.ask("How hot is it?").live.text, "116")
    }

    @Test
    fun aCallAboutTheCheckedCarGivesNoLiveValuesOfTheUsersCarTheAdapterWentBackTo() = runTest {
        val phone = phoneThatCheckedTheCarInTheAd()
        phone.graph.garage.update { it.select(gti) }
        phone.moveDongleTo(FakeCar(null, *hotDrive))
        phone.wait(1.minutes)
        phone.graph.garage.update { it.selectAnotherCar() }
        phone.call()
        val asked = phone.ask("How hot is it?")
        assertContains(asked.facts, "2003 Honda Accord")
        assertFalse("116" in asked.live.text, asked.live.text)
        assertEquals(CallCarTools.NOT_READ, phone.toolAnswer(OttoTool.SummarizeLiveData, "seconds" to "60"))
    }

    @Test
    fun aRecentClearShowsWhenAnotherComputerAnswersFirstWithItsCap() = runTest {
        val phone = phoneWithNotMyCarPicked(FakeCar(adVin, "0120" to "412000018000", "0131" to "4131FFFF\r41310005"))
        phone.connect()
        phone.graph.carChecker.read()
        phone.wait(30.seconds)
        assertEquals(CheckHeadline.ClearedRecently(SinceClear.Driven(5.0, atLeast = false)), phone.known().headline)
    }

    private val Garage.untouched get() = copy(adapters = emptyMap())

    @Test
    fun aCallThatStartsOnTheGarageCarAndMovesToTheCheckedCarKeepsTheCheck() = runTest {
        val phone = phoneWithNotMyCarPicked(FakeCar(adVin, *hotDrive))
        phone.graph.carChecker.type(adVin.value)
        phone.graph.carChecker.lookUp()
        phone.connect()
        phone.graph.carChecker.read()
        phone.wait(30.seconds)
        val checked = phone.known()
        phone.graph.garage.update { it.select(gti) }
        phone.call()
        phone.toolAnswer(OttoTool.UseAnotherCar, "make" to "Honda", "model" to "Accord")
        assertEquals(checked.guest.given, phone.known().guest.given)
        assertEquals(checked.guest.scan, phone.known().guest.scan)
        assertEquals(GuestReason.Buying, phone.known().guest.reason)
        phone.toolAnswer(OttoTool.UseGarageCar)
        phone.toolAnswer(OttoTool.UseAnotherCar, "make" to "Ford", "model" to "Focus")
        assertEquals("Ford Focus", phone.known().name)
        assertEquals(null, phone.known().guest.scan)
    }
}
