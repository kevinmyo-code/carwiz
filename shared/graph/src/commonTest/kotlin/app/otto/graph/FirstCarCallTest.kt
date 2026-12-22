package app.otto.graph

import app.otto.model.Vin
import app.otto.voice.OttoTool
import kotlin.test.Test
import kotlin.test.assertContains
import kotlinx.coroutines.test.runTest

class FirstCarCallTest {
    private val frame = arrayOf("020000" to "42000058180000", "020200" to "4202000301", "020500" to "4205009B")

    @Test
    fun aCallThatSetsUpTheFirstCarGetsTheReadingsOfTheCarTheAdapterIsIn() = runTest {
        val phone = CallPhone(this, FakeCar(Vin.parse("19XFC2F59GE000002")!!, "03" to "43010301", "0105" to "41059C", *frame))
        phone.connect()
        phone.call()
        assertContains(phone.ask("How hot is it?").live.text, "116")
        assertContains(phone.toolAnswer(OttoTool.ReadFreezeFrame), "Freeze frame saved when P0301 set")
    }
}
