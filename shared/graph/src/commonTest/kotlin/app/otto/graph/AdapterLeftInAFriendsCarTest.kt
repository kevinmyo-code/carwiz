package app.otto.graph

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.voice.OttoTool
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class AdapterLeftInAFriendsCarTest {
    private val gti = CarId("gti")
    private val gtiVin = Vin.parse("2T1BURHE0JC000001")!!
    private val frameValues = "020000" to "42000058180000"
    private val friendsCar =
        FakeCar(Vin.parse("1HGCM82633A004352")!!, "03" to "43010301", "0105" to "41059C", "010C" to "410C0BB8", "010D" to "410D00", frameValues, "020200" to "4202000301", "020500" to "4205009B")
    private val gtisCar = FakeCar(gtiVin, "03" to "43010420", "0105" to "41057B", "010C" to "410C0BB8", "010D" to "410D00", frameValues, "020200" to "4202000420", "020500" to "4205007A")
    private val readFromTheAdapter = listOf(OttoTool.SummarizeLiveData to arrayOf("seconds" to "300"), OttoTool.ReadFreezeFrame to emptyArray(), OttoTool.ReadMonitorTests to emptyArray())

    private suspend fun TestScope.backFromTheFriendsCar(): Pair<CallPhone, String> {
        val phone = CallPhone(this, friendsCar)
        phone.graph.garage.load()
        phone.graph.garage.update { it.add(gti, "GTI", gtiVin) }
        phone.connect()
        phone.call()
        phone.toolAnswer(OttoTool.UseAnotherCar, "make" to "Honda", "reason" to "friend")
        assertContains(phone.toolAnswer(OttoTool.ConnectAdapter), "The adapter read the guest car")
        assertContains(phone.ask("How hot is it?").live.text, "116")
        return phone to phone.toolAnswer(OttoTool.UseGarageCar)
    }

    @Test
    fun switchingBackSaysThatTheAdapterIsStillThereAndGivesNoneOfItsReadings() = runTest {
        val (phone, told) = backFromTheFriendsCar()
        assertContains(told, "still plugged into the guest car")
        readFromTheAdapter.forEach { (tool, arguments) -> assertContains(phone.toolAnswer(tool, *arguments), "still plugged into the guest car") }
        assertFalse("116" in phone.ask("How hot is mine?").live.text)
    }

    @Test
    fun aFriendsReadingsAreJudgedByTheRangeOfTheFriendsMake() = runTest {
        val phone = CallPhone(this, FakeCar(Vin.parse("1HGCM82633A004352")!!, "0105" to "410596"))
        phone.graph.garage.load()
        phone.graph.garage.update { it.add(gti, "GTI", gtiVin) }
        phone.connect()
        phone.call()
        phone.toolAnswer(OttoTool.UseAnotherCar, "make" to "BMW", "reason" to "friend")
        phone.toolAnswer(OttoTool.ConnectAdapter)
        assertContains(phone.ask("How hot is it?").live.text, "coolant temperature: normal, 110")
    }

    @Test
    fun movingTheAdapterToTheUsersCarGivesThatCarsReadingsAndNoneOfTheFriends() = runTest {
        val (phone, _) = backFromTheFriendsCar()
        phone.moveDongleTo(gtisCar)
        assertContains(phone.ask("How hot is mine?").live.text, "coolant temperature: normal, 83")
        assertFalse("116" in phone.toolAnswer(OttoTool.SummarizeLiveData, "seconds" to "300"))
        assertContains(phone.toolAnswer(OttoTool.ReadFreezeFrame), "Freeze frame saved when P0420 set")
    }
}
