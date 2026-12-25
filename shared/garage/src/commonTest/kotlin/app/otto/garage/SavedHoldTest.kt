package app.otto.garage

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SavedHoldTest {
    private val file = MemoryFile()
    private val logged = mutableListOf<String>()
    private val hold = SavedHold(file) { topic, message -> logged += "${topic.tag} $message" }

    @Test
    fun aHeldAdapterIsReadBackAfterARestart() = runTest {
        hold.write(NearbyAdapter("00:11", "OBDLink CX"))
        assertEquals(NearbyAdapter("00:11", "OBDLink CX"), SavedHold(file).read())
    }

    @Test
    fun anAdapterWithNoNameIsReadBackByItsAddress() = runTest {
        hold.write(NearbyAdapter("00:11", null))
        assertEquals(NearbyAdapter("00:11", null), hold.read())
    }

    @Test
    fun theCarTheLinkLastReadIsReadBackWithTheAdapter() = runTest {
        val obdLink = NearbyAdapter("00:11", "OBDLink CX")
        val lastReads = listOf(CarId("civic"), null)
        val readBack = lastReads.map {
            hold.write(obdLink, it)
            hold.readLink()
        }
        assertEquals(lastReads.map { SavedLink(obdLink, it) }, readBack)
    }

    @Test
    fun aFileFromBeforeThatSaysNobodyClaimedTheCarNamesNoCar() = runTest {
        file.text = """{"address":"00:11","name":"OBDLink CX","lastRead":{}}"""
        assertEquals(SavedLink(NearbyAdapter("00:11", "OBDLink CX"), lastRead = null), hold.readLink())
    }

    @Test
    fun releasingTheLinkLeavesNothingToRestore() = runTest {
        hold.write(NearbyAdapter("00:11", "OBDLink CX"))
        hold.write(null)
        assertNull(hold.read())
    }

    @Test
    fun theOtherKnownDonglesAreReadBackAlsoWhenNoneIsHeld() = runTest {
        val spare = DongleRead(NearbyAdapter("00:22", null), CarId("truck"))
        val putAway = DongleRead(NearbyAdapter("00:33", "Vgate"), CarId("van"), standsBy = false)
        val obdLink = NearbyAdapter("00:11", "OBDLink CX")
        hold.write(obdLink, CarId("moose"), listOf(spare, putAway))
        assertEquals(SavedLink(obdLink, CarId("moose"), listOf(spare, putAway)), SavedHold(file).readLink())
        hold.write(null, lastRead = null, listOf(spare, putAway))
        assertEquals(SavedLink(null, null, listOf(spare, putAway)), SavedHold(file).readLink())
        assertNull(hold.read())
    }

    @Test
    fun onlyAChangeIsWritten() = runTest {
        val obdLink = NearbyAdapter("00:11", "OBDLink CX")
        hold.write(null)
        assertEquals(0, file.writes)
        hold.write(obdLink)
        SavedHold(file).write(obdLink)
        assertEquals(1, file.writes)
        hold.write(null)
        hold.write(null)
        assertEquals(2, file.writes)
    }

    @Test
    fun noFileMeansNoHeldAdapter() = runTest {
        assertNull(hold.read())
    }

    @Test
    fun anUnreadableFileMeansNoHeldAdapter() = runTest {
        file.text = "{not json"
        assertNull(hold.read())
        assertTrue(logged.single().startsWith("Otto/Ble held adapter not restored"), logged.toString())
    }
}
