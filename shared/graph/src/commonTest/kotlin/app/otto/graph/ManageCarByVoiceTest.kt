package app.otto.graph

import app.otto.garage.Scan
import app.otto.garage.SelectedCar
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.CarScan
import app.otto.obd.Reading
import app.otto.voice.OttoTool
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ManageCarByVoiceTest {
    private val accord = CarId("accord")
    private val gti = CarId("gti")
    private val accordVin = Vin.parse("19XFC2F59GE000002")!!
    private val gtiVin = Vin.parse("2T1BURHE0JC000001")!!
    private val strangerVin = Vin.parse("1HGCM82633A004352")!!
    private val gtisCar = FakeCar(gtiVin, "03" to "43010420")
    private val stranger = FakeCar(strangerVin, "03" to "43010301")

    private suspend fun TestScope.onACall(pluggedInto: FakeCar? = null, gtisVin: Vin? = gtiVin, gtisScans: List<Scan> = emptyList(), picked: CarId = gti): CallPhone {
        val phone = CallPhone(this, pluggedInto ?: gtisCar)
        phone.graph.garage.load()
        phone.graph.garage.update { it.add(accord, "Accord", accordVin).add(gti, "GTI", gtisVin, gtisScans).select(picked) }
        if (pluggedInto != null) phone.connect()
        phone.call()
        return phone
    }

    private fun CallPhone.manage(vararg arguments: Pair<String, String>, saying: String = "Please do that.") = toolAnswer(OttoTool.ManageCar, *arguments, saying = saying)

    private suspend fun CallPhone.garage() = graph.garage.load()

    private fun scanOf(vin: Vin) =
        Scan(Clock.System.now() - 12.days, CarScan(Reading.Read(vin), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.NotRead.NoData, null))

    @Test
    fun switchingMovesTheCallToTheOtherCar() = runTest {
        val phone = onACall()
        assertContains(phone.manage("action" to "switch", "car" to "my Accord"), "This call is now about the Accord")
        assertEquals(accord, phone.garage().ownCar)
        assertContains(phone.ask("What do you know?").facts, "- Car: Accord.")
    }

    @Test
    fun aCarAddedByVoiceIsPickedAndTakesTheDetailsThatFollowAndTheNameTheyGiveIt() = runTest {
        val phone = onACall()
        phone.manage("action" to "add")
        phone.toolAnswer(OttoTool.SaveCarDetails, "make" to "Mazda", "model" to "Miata")
        val garage = phone.garage()
        assertEquals(listOf("Accord", "GTI", "Mazda Miata"), garage.cars.map { it.name })
        assertEquals(garage.cars.last().id, garage.ownCar)
        assertNull(garage.car(gti)?.details?.make)
    }

    @Test
    fun aRenameIsSaved() = runTest {
        val phone = onACall()
        phone.manage("action" to "rename", "name" to "Rabbit")
        assertEquals("Rabbit", phone.garage().car(gti)?.name)
    }

    @Test
    fun aCarIsDeletedWithItsPhotoOnlyAfterAPlainYes() = runTest {
        val phone = onACall()
        assertContains(phone.manage("action" to "delete"), "Not deleted yet.")
        assertEquals(2, phone.garage().cars.size)
        assertEquals("Deleted the GTI, with everything the app kept about it. This call is now about the Accord.", phone.manage("action" to "delete", saying = "Yes, delete it."))
        assertEquals(listOf(accord), phone.garage().cars.map { it.id })
        assertEquals(listOf(gti), phone.photosRemoved)
    }

    @Test
    fun aVinReadOutIsSavedAfterAPlainYesAndOneTheCarGaveStays() = runTest {
        val phone = onACall(gtisVin = null)
        val said = "2T1 BURHE 0JC 000001"
        assertContains(phone.manage("action" to "set_vin", "vin" to said), "Not saved yet.")
        assertNull(phone.garage().car(gti)?.vin)
        assertContains(phone.manage("action" to "set_vin", "vin" to said, saying = "Yes."), "Saved: the GTI now has that VIN.")
        assertEquals(gtiVin, phone.garage().car(gti)?.vin)
        assertContains(phone.manage("action" to "set_vin", "vin" to accordVin.value), "another car in the garage already has that VIN")
    }

    @Test
    fun aVinTheCarGaveTheAdapterIsNotReplaced() = runTest {
        val phone = onACall(gtisScans = listOf(scanOf(gtiVin)))
        assertContains(phone.manage("action" to "set_vin", "vin" to strangerVin.value), "gave its own VIN to the adapter, and that one stays")
        assertEquals(gtiVin, phone.garage().car(gti)?.vin)
    }

    @Test
    fun aCarTheAdapterFoundIsNamedByVoiceAndKeepsItsScan() = runTest {
        val phone = onACall(pluggedInto = stranger)
        assertContains(phone.toolAnswer(OttoTool.ConnectAdapter), "The read is not saved on a car yet.")
        assertContains(phone.manage("action" to "name_found", "car" to "Accord"), "Nothing was saved: the car the adapter read is not the Accord")
        assertContains(phone.manage("action" to "name_found", "name" to "Van"), "Saved what the adapter read on the Van")
        val van = phone.garage().cars.last()
        assertEquals("Van" to strangerVin, van.name to van.vin)
        assertEquals(1, van.scans.size)
        assertEquals(van.id, phone.garage().ownCar)
        val asked = phone.ask("Anything wrong?")
        assertContains(asked.facts, "Trouble codes: P0301")
        assertFalse("another car" in asked.facts, asked.facts)
    }

    @Test
    fun aFoundCarWithNoVinSavedYetIsClaimedByTheGarageCarItIs() = runTest {
        val phone = onACall(pluggedInto = stranger, gtisVin = null, picked = accord)
        phone.toolAnswer(OttoTool.ConnectAdapter)
        assertContains(phone.manage("action" to "name_found", "car" to "GTI"), "Saved what the adapter read on the GTI")
        assertEquals(strangerVin, phone.garage().car(gti)?.vin)
        assertEquals(gti, phone.garage().ownCar)
    }

    @Test
    fun aFoundCarThatIsNotTheirsStaysOutOfTheGarageAndTheCallMovesToIt() = runTest {
        val phone = onACall(pluggedInto = stranger)
        phone.toolAnswer(OttoTool.ConnectAdapter)
        assertContains(phone.manage("action" to "not_mine"), "The adapter read the guest car, and nothing from the read is saved.")
        assertEquals(listOf(accord, gti), phone.garage().cars.map { it.id })
        assertEquals(SelectedCar.AnotherCar(gti), phone.garage().selected)
        assertContains(phone.ask("What is wrong with it?").facts, "P0301")
        assertContains(phone.toolAnswer(OttoTool.ReadMonitorTests), "Monitor test results")
    }

    @Test
    fun aGuestCarTheUserBoughtIsAddedThenReadOntoTheNewCar() = runTest {
        val phone = onACall(pluggedInto = stranger)
        phone.toolAnswer(OttoTool.UseAnotherCar, "make" to "Honda", "reason" to "buying")
        assertContains(phone.toolAnswer(OttoTool.ConnectAdapter), "The adapter read the guest car")
        phone.manage("action" to "add", "name" to "Van")
        assertEquals("Van", phone.garage().run { ownCar?.let(::car) }?.name)
        assertContains(phone.toolAnswer(OttoTool.ConnectAdapter), "The read is not saved on a car yet.")
        assertContains(phone.manage("action" to "name_found", "car" to "Van"), "Saved what the adapter read on the Van")
        val van = phone.garage().cars.last()
        assertEquals(strangerVin to 1, van.vin to van.scans.size)
        assertEquals(3, phone.garage().cars.size)
        assertContains(phone.ask("Anything wrong?").facts, "Trouble codes: P0301")
    }

    @Test
    fun switchingOutOfAGuestCarLetsTheUsersOwnReadsBackIn() = runTest {
        val phone = onACall(pluggedInto = gtisCar)
        phone.toolAnswer(OttoTool.UseAnotherCar, "make" to "Honda", "reason" to "friend")
        phone.manage("action" to "switch", "car" to "GTI")
        val before = phone.garage().car(gti)!!.scans.size
        assertContains(phone.toolAnswer(OttoTool.ConnectAdapter), "Trouble codes: P0420")
        assertEquals(before + 1, phone.garage().car(gti)!!.scans.size)
    }
}
