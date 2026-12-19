package app.otto.voice

import app.otto.model.ServiceWork
import kotlin.coroutines.cancellation.CancellationException

internal class QuickCheckCall {
    private var offered = false
    private var saved = false
    private var answered = false

    fun seen(car: CarSnapshot): CarSnapshot = when (car) {
        CarSnapshot.NoCar, is CarSnapshot.Guest -> car
        is CarSnapshot.NotScanned -> car.copy(setup = seen(car.setup))
        is CarSnapshot.Scanned -> car.copy(setup = seen(car.setup))
    }

    private fun seen(setup: CarSetup): CarSetup {
        if (setup.quickCheckOfferDue && MaintenanceFacts.offeredNow(setup)) offered = true
        return setup.copy(quickCheckOfferDue = setup.quickCheckOfferDue || offered, quickCheckAnsweredThisCall = answered)
    }

    suspend fun spoke(tools: CarTools, timer: TurnTimer) {
        if (!offered || saved) return
        saved = true
        try {
            tools.quickCheckOffered()
            timer.quickCheckOffered()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failed: Exception) {
            timer.quickCheckOfferNotSaved(failed)
        }
    }

    fun saved(saves: List<CleanSave>) {
        if (saves.any { (it is CleanSave.ServiceLogged && it.work is ServiceWork.Listed) || it is CleanSave.ServiceSkipped }) answered = true
    }
}
