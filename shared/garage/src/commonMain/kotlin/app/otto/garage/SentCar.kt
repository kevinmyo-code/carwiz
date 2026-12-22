package app.otto.garage

import kotlin.time.Instant
import kotlinx.serialization.Serializable

data class SentCar(val link: TransferLink, val until: Instant)

@Serializable
internal data class SentCarRecord(val code: String, val key: String, val until: Long) {
    fun sent(): SentCar? = TransferLink.of(code, key)?.let { SentCar(it, Instant.fromEpochMilliseconds(until)) }

    companion object {
        fun of(sent: SentCar) = SentCarRecord(sent.link.code, sent.link.key, sent.until.toEpochMilliseconds())
    }
}
