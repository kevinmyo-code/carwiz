package app.otto.garage

import app.otto.sync.SyncCipher
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class FakeCarTransferServer(private val now: Instant) : CarTransferServer {
    class Row(val claim: String, var sealed: ByteArray?, var taken: Boolean = false, var saved: Boolean = false)

    val rows = mutableMapOf<String, Row>()
    var offline = false
    var losesConfirms = false
    var confirmsToLose = 0

    override fun address(link: TransferLink) = "https://otto.test/car/${link.code}#${link.key}"

    override suspend fun offer(claim: String, sealed: ByteArray): TransferAnswer<OfferedCar> = answered {
        val code = "code-${rows.size}".padEnd(22, '_')
        rows[code] = Row(claim, sealed)
        TransferAnswer.Done(OfferedCar(code, now + 6.days))
    }

    override suspend fun state(code: String): TransferAnswer<SentState> =
        answered { withRow(code) { TransferAnswer.Done(when { it.saved -> SentState.Received; it.taken -> SentState.Taken; else -> SentState.Waiting }) } }

    override suspend fun cancel(code: String): TransferAnswer<Unit> = answered {
        withRow(code) { row ->
            if (row.taken) return@withRow TransferAnswer.Refused(TransferRefusal.Taken)
            rows.remove(code)
            TransferAnswer.Done(Unit)
        }
    }

    override suspend fun open(code: String, claim: String): TransferAnswer<SealedCar> = answered {
        claimed(code, claim) { row -> row.sealed?.let { TransferAnswer.Done(SealedCar(it, now, true)) } ?: TransferAnswer.Refused(TransferRefusal.Taken) }
    }

    override suspend fun take(code: String, claim: String): TransferAnswer<Unit> = answered {
        claimed(code, claim) { row ->
            row.taken = true
            TransferAnswer.Done(Unit)
        }
    }

    override suspend fun received(code: String, claim: String): TransferAnswer<Unit> =
        if (losesConfirms || confirmsToLose-- > 0) TransferAnswer.Refused(TransferRefusal.NoAnswer) else answered { claimed(code, claim) { row ->
            row.sealed = null
            row.saved = true
            TransferAnswer.Done(Unit)
        } }

    private fun <T> answered(answer: () -> TransferAnswer<T>): TransferAnswer<T> = if (offline) TransferAnswer.Refused(TransferRefusal.NoAnswer) else answer()

    private fun <T> withRow(code: String, answer: (Row) -> TransferAnswer<T>): TransferAnswer<T> = rows[code]?.let(answer) ?: TransferAnswer.Refused(TransferRefusal.Gone)

    private fun <T> claimed(code: String, claim: String, answer: (Row) -> TransferAnswer<T>): TransferAnswer<T> =
        withRow(code) { row -> if (row.claim == claim) answer(row) else TransferAnswer.Refused(TransferRefusal.Gone) }
}

object KeyedCipher : SyncCipher {
    override fun seal(key: ByteArray, plain: ByteArray, context: ByteArray): ByteArray = mac(key, context + plain) + plain.mixed(key)

    override fun open(key: ByteArray, sealed: ByteArray, context: ByteArray): ByteArray? {
        val plain = sealed.copyOfRange(MAC_BYTES, sealed.size).mixed(key)
        return plain.takeIf { mac(key, context + it).contentEquals(sealed.copyOf(MAC_BYTES)) }
    }

    override fun mac(key: ByteArray, data: ByteArray): ByteArray {
        val lanes = LongArray(4) { 17L + it }
        for (byte in key + data) for (lane in lanes.indices) lanes[lane] = (lanes[lane] xor byte.toLong()) * (1099511628211L + 2 * lane)
        return ByteArray(MAC_BYTES) { at -> (lanes[at / 8] ushr (8 * (at % 8))).toByte() }
    }

    private fun ByteArray.mixed(key: ByteArray) = ByteArray(size) { (this[it].toInt() xor key[it % key.size].toInt()).toByte() }

    private const val MAC_BYTES = 32
}
