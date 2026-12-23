package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.Miles
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal object CarPackageLimits {
    const val MOST_BYTES = 2_900_000
    const val MOST_PIECES = 10_000
    const val MOST_ENTRIES = 5_000
    private const val MOST_TEXT = 300
    private const val MOST_MILES = 2_000_000
    private const val MOST_MONTHS_AGO = 1_200
    private val YEARS = 1900..2100
    private val EARLIEST = Instant.parse("1980-01-01T00:00:00Z")
    private val CLOCKS_DIFFER_BY = 1.days

    fun textFits(body: JsonElement): Boolean = when (body) {
        is JsonPrimitive -> body.content.length <= MOST_TEXT
        is JsonArray -> body.all(::textFits)
        is JsonObject -> body.values.all(::textFits)
    }

    fun couldHaveHappened(piece: CarPiece, sentAt: Instant): Boolean = when (piece) {
        is CarPiece.Told -> piece.details.year.let { it == null || it in YEARS }
        is CarPiece.OdometerTold -> listOfNotNull(piece.reading, piece.beforeService?.told).all { it.at.isBefore(sentAt) && it.miles.isPlausible() }
        is CarPiece.OdometerRead -> piece.reading.at.isBefore(sentAt) && piece.reading.miles.isPlausible()
        is CarPiece.Logged -> piece.entry.done.isBefore(sentAt) && piece.entry.mileage.isPlausible()
        is CarPiece.Scanned -> piece.scan.at.isBefore(sentAt)
        is CarPiece.Cleared -> piece.clear.at.isBefore(sentAt) && piece.clear.miles.isPlausible()
        is CarPiece.Identity, is CarPiece.Named, is CarPiece.Noted, is CarPiece.Interval, is CarPiece.Diagnosed, is CarPiece.LeftFactoryWith -> true
    }

    private fun DoneWhen.isBefore(sentAt: Instant): Boolean = when (this) {
        is DoneWhen.On -> roughly.isBefore(sentAt)
        is DoneWhen.About -> toldAt.isBefore(sentAt) && monthsAgo <= MOST_MONTHS_AGO
    }

    private fun Instant.isBefore(sentAt: Instant): Boolean = this in EARLIEST..sentAt + CLOCKS_DIFFER_BY

    private fun Miles?.isPlausible(): Boolean = this == null || value <= MOST_MILES
}
