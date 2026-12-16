package app.otto.cartools

import app.otto.garage.CallRead
import app.otto.obd.Reading

internal fun <T, R> CallRead<T>.answered(unavailable: (String) -> R, read: (T) -> R): R = when (this) {
    CallRead.NoAdapter -> unavailable("the adapter is not connected")
    CallRead.LinkLost -> unavailable("the adapter link dropped during the read")
    CallRead.InProgress -> unavailable("the car has not finished answering, and the engine may be off")
    is CallRead.Done -> when (val reading = reading) {
        is Reading.NotRead -> unavailable(reason(reading))
        is Reading.Read -> read(reading.value)
    }
}
