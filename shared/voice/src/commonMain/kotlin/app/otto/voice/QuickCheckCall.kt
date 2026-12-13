package app.otto.voice

internal class QuickCheckCall {
    private var offered = false
    private var saved = false
    private var answered = false

    fun seen(car: CarSnapshot): CarSnapshot = when (car) {
        CarSnapshot.NoCar -> car
        is CarSnapshot.NotScanned -> car.copy(setup = seen(car.setup))
        is CarSnapshot.Scanned -> car.copy(setup = seen(car.setup))
    }

    private fun seen(setup: CarSetup): CarSetup {
        if (setup.quickCheckOfferDue && MaintenanceFacts.offeredNow(setup)) offered = true
        return setup.copy(quickCheckOfferDue = setup.quickCheckOfferDue || offered, quickCheckAnsweredThisCall = answered)
    }

    suspend fun saveOffer(tools: CarTools) {
        if (!offered || saved) return
        saved = true
        tools.quickCheckOffered()
    }

    fun saved(saves: List<CleanSave>) {
        if (saves.any { it is CleanSave.ServiceLogged || it is CleanSave.ServiceSkipped }) answered = true
    }
}
