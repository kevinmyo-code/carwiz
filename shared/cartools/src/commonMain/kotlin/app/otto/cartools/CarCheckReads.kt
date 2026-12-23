package app.otto.cartools

import app.otto.garage.AdapterPlace
import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.LiveStatus
import app.otto.garage.SavedCar
import app.otto.garage.ScreenRead
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.MonitorTests
import app.otto.voice.whyNotThisCar
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull

class CarCheckReads(
    internal val garage: Flow<Garage?>,
    private val link: Flow<LinkState>,
    private val placesFor: (CarId) -> Flow<AdapterPlace>,
    internal val live: StateFlow<CallLive>,
    internal val testsNow: StateFlow<CallRead<MonitorTests>>,
    internal val settledTests: suspend (within: Duration, fresh: Boolean) -> CallRead<MonitorTests>,
    internal val readTestsAgain: () -> Unit,
    internal val readFor: suspend (Set<ScreenRead>) -> Nothing,
    internal val onACall: Flow<Boolean>,
    internal val units: () -> Units,
) {
    internal fun saved(car: CarId): Flow<SavedCar> = garage.mapNotNull { it?.car(car) }.distinctUntilChanged()

    internal fun sightOf(car: CarId): Flow<AdapterSight> = combine(link, placesFor(car)) { link, place ->
        val elsewhere = reads(place).whyNotThisCar
        when {
            link !is LinkState.Connected -> AdapterSight.Away(readThisCar = elsewhere == null)
            elsewhere != null -> AdapterSight.Elsewhere(elsewhere)
            else -> AdapterSight.OnThisCar
        }
    }.distinctUntilChanged()

    internal fun liveSeen(sight: AdapterSight): CallLive = when (sight) {
        AdapterSight.OnThisCar -> live.value.let { if (it.status == LiveStatus.Off || it.status == LiveStatus.NoAdapter) starting else it }
        is AdapterSight.Away, is AdapterSight.Elsewhere -> noAdapter
    }

    internal fun testsSeen(sight: AdapterSight): CallRead<MonitorTests> = when (sight) {
        AdapterSight.OnThisCar -> testsNow.value
        is AdapterSight.Away -> testsNow.value.takeIf { sight.readThisCar && it is CallRead.Done } ?: CallRead.NoAdapter
        is AdapterSight.Elsewhere -> CallRead.NoAdapter
    }

    internal companion object {
        val starting = CallLive(LiveStatus.Asking, emptyMap())
        private val noAdapter = CallLive(LiveStatus.NoAdapter, emptyMap())
    }
}

internal sealed interface AdapterSight {
    data object OnThisCar : AdapterSight

    data class Elsewhere(val why: String) : AdapterSight

    data class Away(val readThisCar: Boolean) : AdapterSight
}
