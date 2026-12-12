package app.otto.car

import app.otto.garage.Garage
import app.otto.voice.CarSnapshot
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest

private val LOOK_AGAIN_EVERY = 1.hours

@OptIn(ExperimentalCoroutinesApi::class)
fun freshCarSnapshots(garage: Flow<Garage?>, now: () -> Instant): Flow<CarSnapshot> =
    garage.transformLatest { current ->
        while (true) {
            emit(carSnapshot(current, now()))
            delay(LOOK_AGAIN_EVERY)
        }
    }.distinctUntilChanged()
