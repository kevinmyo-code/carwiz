package app.otto.garage

import app.otto.model.CarId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Giving(val car: CarId, val state: SendState? = null, val busy: Boolean = true, val failed: TransferRefusal? = null)

sealed interface Taking {
    data object Opening : Taking

    data class Offered(val offered: CarToTake, val adding: Boolean = false, val failed: Boolean = false) : Taking

    data class Ended(val why: TakeEnd) : Taking

    data class Added(val car: CarId) : Taking
}

enum class TakeEnd { Gone, Taken, Own, NoAnswer, Unreadable }

class HandoverDesk(private val handovers: CarHandovers, private val scope: CoroutineScope) {
    private val given = MutableStateFlow<Giving?>(null)
    private val taken = MutableStateFlow<Taking?>(null)
    private var link: TransferLink? = null
    private val giveWork = mutableMapOf<CarId, Job>()
    private var takeWork: Job? = null

    val giving: StateFlow<Giving?> = given.asStateFlow()
    val taking: StateFlow<Taking?> = taken.asStateFlow()

    fun look(car: CarId) {
        if (given.value?.car != car || giveWork[car]?.isActive != true) given.value = Giving(car)
        give(car, handovers::state)
    }

    fun send(car: CarId) = give(car, handovers::send)

    fun cancel(car: CarId) = give(car, handovers::cancel)

    fun opened(url: String): Boolean {
        if (!TransferLink.isCarLink(url)) return false
        if (adding) return true
        takeWork?.cancel()
        link = TransferLink.opened(url)
        if (link == null) taken.value = Taking.Ended(TakeEnd.Unreadable) else openAgain()
        return true
    }

    fun openAgain() {
        val from = link?.takeUnless { adding } ?: return
        takeWork?.cancel()
        taken.value = Taking.Opening
        takeWork = scope.launch {
            taken.value = when (val end = handovers.open(from)) {
                is OpenedTransfer.Car -> Taking.Offered(end.offered)
                OpenedTransfer.Unreadable -> Taking.Ended(TakeEnd.Unreadable)
                is OpenedTransfer.Refused -> Taking.Ended(end.why.takeEnd())
            }
        }
    }

    fun add() {
        val from = link ?: return
        val shown = taken.value as? Taking.Offered ?: return
        if (shown.adding) return
        taken.value = shown.copy(adding = true, failed = false)
        takeWork = scope.launch {
            taken.value = when (val end = handovers.take(from, shown.offered)) {
                is TransferAnswer.Done -> Taking.Added(end.value)
                is TransferAnswer.Refused -> end.why.takeEnd().let { if (it == TakeEnd.NoAnswer) shown.copy(failed = true) else Taking.Ended(it) }
            }
        }
    }

    fun close() {
        if (adding) return
        takeWork?.cancel()
        link = null
        taken.value = null
    }

    private val adding: Boolean get() = (taken.value as? Taking.Offered)?.adding == true

    private fun give(car: CarId, step: suspend (CarId) -> SendState) {
        if (giveWork[car]?.isActive == true) return
        given.update { if (it?.car == car) it.copy(busy = true, failed = null) else Giving(car) }
        giveWork[car] = scope.launch {
            val end = step(car)
            given.update { shown ->
                when {
                    shown?.car != car -> shown
                    end is SendState.Refused -> shown.copy(busy = false, failed = end.why)
                    else -> Giving(car, end, busy = false)
                }
            }
        }
    }

    private fun TransferRefusal.takeEnd(): TakeEnd = when (this) {
        TransferRefusal.Gone -> TakeEnd.Gone
        TransferRefusal.Taken -> TakeEnd.Taken
        TransferRefusal.Own -> TakeEnd.Own
        TransferRefusal.TooMany, TransferRefusal.NoAnswer -> TakeEnd.NoAnswer
    }
}
