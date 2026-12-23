package app.otto.graph

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.voice.OttoTool
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ScanAgainByVoiceTest {
    private val gti = CarId("gti")
    private val vin = Vin.parse("2T1BURHE0JC000001")!!
    private val car = FakeCar(vin, "03" to "43010420")

    private suspend fun TestScope.onACallAboutTheConnectedCar(): CallPhone {
        val phone = CallPhone(this, car)
        phone.graph.garage.load()
        phone.graph.garage.update { it.add(gti, "GTI", vin) }
        phone.connect()
        phone.call()
        return phone
    }

    @Test
    fun aScannedCarThatIsConnectedIsReadAgainAndItsNewCodesReachTheCarFacts() = runTest {
        val phone = onACallAboutTheConnectedCar()
        val before = phone.ask("Anything wrong?")
        assertContains(before.facts, "Trouble codes: P0420")
        assertContains(before.tools, OttoTool.ConnectAdapter)
        car.says("03" to "43010301")
        val told = phone.toolAnswer(OttoTool.ConnectAdapter)
        assertContains(told, "Trouble codes: P0301")
        assertFalse("P0420" in told, told)
        val after = phone.ask("And now?")
        assertContains(after.facts, "Trouble codes: P0301")
        assertEquals(2, phone.graph.garage.load().car(gti)?.scans?.size)
    }
}
