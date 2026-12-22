package app.otto.garage

import kotlin.time.Instant

class OfferedCar(val code: String, val until: Instant)

class SealedCar(val sealed: ByteArray, val sentAt: Instant, val sellerAppConfirmed: Boolean)

enum class SentState { Waiting, Taken, Received }

enum class TransferRefusal { Gone, Taken, Own, TooMany, NoAnswer }

sealed interface TransferAnswer<out T> {
    data class Done<T>(val value: T) : TransferAnswer<T>

    data class Refused(val why: TransferRefusal) : TransferAnswer<Nothing>
}

interface CarTransferServer {
    fun address(link: TransferLink): String

    suspend fun offer(claim: String, sealed: ByteArray): TransferAnswer<OfferedCar>

    suspend fun state(code: String): TransferAnswer<SentState>

    suspend fun cancel(code: String): TransferAnswer<Unit>

    suspend fun open(code: String, claim: String): TransferAnswer<SealedCar>

    suspend fun take(code: String, claim: String): TransferAnswer<Unit>

    suspend fun received(code: String, claim: String): TransferAnswer<Unit>
}
