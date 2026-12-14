package app.otto.garage

import app.otto.obd.FreezeFrame
import app.otto.obd.Reading
import kotlin.time.Instant

data class NewestFrame(val frame: FreezeFrame.Stored, val readAt: Instant)

fun SavedCar.newestFrame(): NewestFrame? {
    val newestFirst = scans.asReversed()
    val frame = newestFirst.firstNotNullOfOrNull { it.storedFrame() } ?: return null
    val read = newestFirst.dropWhile { it.storedFrame() != frame }.takeWhile { it.storedFrame() == frame }.last()
    return NewestFrame(frame, read.at)
}

private fun Scan.storedFrame(): FreezeFrame.Stored? = (reads.freezeFrame as? Reading.Read)?.value as? FreezeFrame.Stored
