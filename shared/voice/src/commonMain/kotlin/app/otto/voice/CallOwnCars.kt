package app.otto.voice

import app.otto.model.CarId
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal class CallOwnCars(
    private val garage: OwnCars,
    private val callIsOnGuest: () -> Boolean,
    private val toOwnCar: suspend (leavesGuest: Boolean) -> Unit,
    private val toFoundGuest: suspend (scan: GuestScan, sameGuest: Boolean) -> Unit,
) : OwnCars by garage {
    override suspend fun pick(car: CarId): CarChange = moving({ garage.pick(car) }) { it == CarChange.Done }

    override suspend fun add(name: String?): CarId = moving({ garage.add(name) }) { true }

    override suspend fun saveFoundAsNew(name: String?): FoundCar = moving({ garage.saveFoundAsNew(name) }) { it is FoundCar.Saved }

    override suspend fun saveFoundOn(car: CarId): FoundCar = moving({ garage.saveFoundOn(car) }) { it is FoundCar.Saved }

    override suspend fun foundIsNotMine(): GuestScan? = withContext(NonCancellable) {
        val onGuest = callIsOnGuest()
        garage.foundIsNotMine()?.also { toFoundGuest(it, onGuest) }
    }

    private suspend fun <T> moving(change: suspend () -> T, moved: (T) -> Boolean): T = withContext(NonCancellable) {
        val leavesGuest = callIsOnGuest()
        change().also { if (moved(it)) toOwnCar(leavesGuest) }
    }
}
