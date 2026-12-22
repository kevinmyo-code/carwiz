package app.otto.model

import kotlin.jvm.JvmInline
import kotlin.time.Instant

@JvmInline
value class Miles(val value: Int)

enum class OdometerSource { Car, Told, Estimated }

data class OdometerReading(val miles: Miles, val at: Instant, val source: OdometerSource)
