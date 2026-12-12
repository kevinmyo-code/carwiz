package app.otto.car

import app.otto.garage.OnDemand
import app.otto.obd.Reading

internal fun <T, R> OnDemand<T>.answered(unavailable: (String) -> R, read: (T) -> R): R = when (this) {
    OnDemand.NoAdapter -> unavailable("the adapter is not connected")
    OnDemand.LinkLost -> unavailable("the adapter link dropped during the read")
    OnDemand.TookTooLong -> unavailable("the car did not answer in time, and the engine may be off")
    is OnDemand.Done -> when (val reading = reading) {
        is Reading.NotRead -> unavailable(reason(reading))
        is Reading.Read -> read(reading.value)
    }
}
