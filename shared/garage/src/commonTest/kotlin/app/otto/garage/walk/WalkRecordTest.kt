package app.otto.garage.walk

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class WalkRecordTest {
    private val at = Instant.parse("2026-12-22T15:00:00Z")
    private val shot = WalkShot(WalkRing.Low, 7, heading = 71.5, pitch = 3.25, at = at)
    private val record = WalkRecord(WalkFrame(2048, 1536, focalPx = 1520.5), listOf(shot))

    @Test
    fun aRecordReadsBackAsItWasWritten() {
        val high = WalkShot(WalkRing.High, 35, 352.0, -30.0, at)
        val two = record.with(high, WalkFrame(2048, 1536, focalPx = null))
        assertEquals(two, WalkRecord.parse(two.encoded()))
        assertEquals(CarWalk().with(WalkRing.Low, 7).with(WalkRing.High, 35), two.walk)
    }

    @Test
    fun theFileHasTheFormatThatTheDocsGive() {
        assertEquals(
            """{"frame":{"width":2048,"height":1536,"focalPx":1520.5},"shots":[{"ring":"low","slot":7,"heading":71.5,"pitch":3.25,"at":"2026-12-22T15:00:00Z","file":"low-007.jpg"}],"version":1}""",
            record.encoded(),
        )
    }

    @Test
    fun aSecondPhotoOfASlotReplacesTheFirst() {
        val again = shot.copy(heading = 69.0)
        assertEquals(listOf(again), record.with(again, record.frame).shots)
    }

    @Test
    fun aDamagedRecordIsNotRead() {
        val good = record.encoded()
        for (bad in listOf("", "{", "[]", good.dropLast(3), good.replace("\"version\":1", "\"version\":2"), good.replace("low-007.jpg", "../garage.json"), good.replace("\"slot\":7", "\"slot\":36"))) {
            assertEquals(null, WalkRecord.parse(bad), bad)
        }
        assertFailsWith<IllegalArgumentException> { WalkShot(WalkRing.Low, 36, 0.0, 0.0, at) }
    }
}
