package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant

data class CallNote(val call: Instant, val car: CarId?, val text: String)
