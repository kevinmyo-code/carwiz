package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.sync.SyncCipher
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class CarToTake(val car: SavedCar, val sentAt: Instant, val sellerAppConfirmed: Boolean, val joins: CarId?)

sealed interface OpenedTransfer {
    data class Car(val offered: CarToTake) : OpenedTransfer

    data object Unreadable : OpenedTransfer

    data class Refused(val why: TransferRefusal) : OpenedTransfer
}

sealed interface SendState {
    data class Waiting(val address: String, val until: Instant) : SendState

    data object Taken : SendState

    data object Received : SendState

    data object NotSent : SendState

    data class Refused(val why: TransferRefusal) : SendState
}

class CarHandovers(
    private val saved: SavedGarage,
    private val server: CarTransferServer,
    private val cipher: SyncCipher,
    private val clock: Clock,
    private val log: DebugLog,
    private val packing: CoroutineContext = Dispatchers.Default,
) {
    suspend fun send(car: CarId): SendState = withContext(NonCancellable) { sendWhole(car) }

    private suspend fun sendWhole(car: CarId): SendState {
        val sending = saved.load().car(car) ?: return SendState.NotSent
        val seal = CarPackageSeal.new(cipher)
        val sealed = withContext(packing) { seal.seal(sending.packed()) }
        val offered = when (val answer = server.offer(seal.claim, sealed)) {
            is TransferAnswer.Done -> answer.value
            is TransferAnswer.Refused -> return refused("send", answer.why)
        }
        val link = TransferLink.of(offered.code, seal.key) ?: return refused("send", TransferRefusal.NoAnswer)
        val sent = SentCar(link, offered.until)
        saved.update { garage -> garage.changeCar(car) { it.copy(sent = sent) } }
        return waiting(sent)
    }

    suspend fun state(car: CarId): SendState {
        val sent = saved.load().car(car)?.sent ?: return SendState.NotSent
        return when (val answer = server.state(sent.link.code)) {
            is TransferAnswer.Done -> when (answer.value) {
                SentState.Waiting -> waiting(sent)
                SentState.Taken -> SendState.Taken
                SentState.Received -> SendState.Received
            }
            is TransferAnswer.Refused -> if (answer.why == TransferRefusal.Gone) forgotten(car, sent) else refused("check", answer.why)
        }
    }

    suspend fun cancel(car: CarId): SendState {
        val sent = saved.load().car(car)?.sent ?: return SendState.NotSent
        return when (val answer = server.cancel(sent.link.code)) {
            is TransferAnswer.Done -> forgotten(car, sent)
            is TransferAnswer.Refused -> when (answer.why) {
                TransferRefusal.Gone -> forgotten(car, sent)
                TransferRefusal.Taken -> state(car)
                TransferRefusal.Own, TransferRefusal.TooMany, TransferRefusal.NoAnswer -> refused("cancel", answer.why)
            }
        }
    }

    suspend fun open(link: TransferLink): OpenedTransfer {
        val seal = CarPackageSeal.of(link, cipher) ?: return OpenedTransfer.Unreadable
        val sent = when (val answer = server.open(link.code, seal.claim)) {
            is TransferAnswer.Done -> answer.value
            is TransferAnswer.Refused -> return OpenedTransfer.Refused(answer.why)
        }
        val car = withContext(packing) { seal.open(sent.sealed)?.let { unpacked(it, CarId("from-${link.code}"), sent.sentAt) } }
        if (car == null) {
            log.write(LogTopic.Garage, "a car from a link could not be read, ${sent.sealed.size} bytes")
            return OpenedTransfer.Unreadable
        }
        return OpenedTransfer.Car(CarToTake(car, sent.sentAt, sent.sellerAppConfirmed, joins = saved.load().alreadyHolding(car)?.id))
    }

    suspend fun take(link: TransferLink, offered: CarToTake): TransferAnswer<CarId> = withContext(NonCancellable) { takeWhole(link, offered) }

    private suspend fun takeWhole(link: TransferLink, offered: CarToTake): TransferAnswer<CarId> {
        val claim = CarPackageSeal.of(link, cipher)?.claim ?: return TransferAnswer.Refused(TransferRefusal.Gone)
        val taken = server.take(link.code, claim)
        if (taken is TransferAnswer.Refused) return taken
        var added = offered.car.id
        val kept = saved.sync(tellUser = true) { before ->
            val (garage, id) = before.garage.receiving(offered.car, clock.now())
            added = id
            before.copy(garage = garage)
        }
        if (kept == null) {
            log.write(LogTopic.Garage, "a car from a link is not on the phone's storage yet, so the server keeps its copy until the link ends")
            return if (saved.load().car(added) == null) TransferAnswer.Refused(TransferRefusal.NoAnswer) else TransferAnswer.Done(added)
        }
        confirm(link, claim)
        return TransferAnswer.Done(added)
    }

    private suspend fun confirm(link: TransferLink, claim: String) {
        repeat(CONFIRM_TRIES) { tried ->
            if (tried > 0) delay(BETWEEN_CONFIRMS)
            val answer = server.received(link.code, claim)
            if (answer !is TransferAnswer.Refused) return
            refused("confirm", answer.why)
            if (answer.why != TransferRefusal.NoAnswer) return
        }
    }

    private fun waiting(sent: SentCar) = SendState.Waiting(server.address(sent.link), sent.until)

    private suspend fun forgotten(car: CarId, sent: SentCar): SendState {
        saved.update { garage -> garage.changeCar(car) { if (it.sent == sent) it.copy(sent = null) else it } }
        return SendState.NotSent
    }

    private fun refused(step: String, why: TransferRefusal): SendState {
        log.write(LogTopic.Garage, "a car transfer's $step was refused: $why")
        return SendState.Refused(why)
    }

    private companion object {
        const val CONFIRM_TRIES = 3
        val BETWEEN_CONFIRMS = 2.seconds
    }
}
