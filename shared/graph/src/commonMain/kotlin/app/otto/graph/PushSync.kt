package app.otto.graph

import app.otto.backend.PushRegistrations
import app.otto.backend.PushSent
import app.otto.backend.PushSignup
import app.otto.garage.Garage
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.voice.VehicleKey
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

class PushSync(
    private val server: PushRegistrations,
    private val token: StateFlow<String?>,
    private val garage: Flow<Garage?>,
    private val recallAlerts: StateFlow<Boolean>,
    private val timeZone: () -> String,
    private val log: DebugLog,
    private val firstWait: Duration = FIRST_WAIT,
    private val longestWait: Duration = LONGEST_WAIT,
) {
    suspend fun run() {
        combine(token.filterNotNull(), garage.filterNotNull(), recallAlerts) { token, garage, alerts -> PushSignup(token, timeZone(), alerts, watched(garage)) }
            .distinctUntilChanged()
            .collectLatest { keepRegistered(it) }
    }

    private suspend fun keepRegistered(signup: PushSignup) {
        var wait = firstWait
        while (true) {
            val timesForgotten = server.timesInstallForgotten.value
            when (val sent = server.register(signup)) {
                PushSent.Stored -> {
                    server.timesInstallForgotten.first { it != timesForgotten }
                    wait = firstWait
                }
                is PushSent.Refused -> return log.write(LogTopic.Garage, "push registration refused: ${sent.why}")
                is PushSent.Failed -> {
                    log.write(LogTopic.Garage, "push registration failed, retrying in $wait: ${sent.why}")
                    delay(wait)
                    wait = (wait * 2).coerceAtMost(longestWait)
                }
            }
        }
    }

    private fun watched(garage: Garage): List<VehicleKey> = garage.cars.mapNotNull { VehicleKey.of(it.details) }.distinct()

    private companion object {
        val FIRST_WAIT = 30.seconds
        val LONGEST_WAIT = 6.hours
    }
}
