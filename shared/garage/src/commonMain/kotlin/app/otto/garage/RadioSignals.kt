package app.otto.garage

import kotlin.time.Duration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

enum class RadioPermission { NotAsked, Allowed, Refused }

enum class RadioPower { Settling, On, Off }

sealed interface RadioAnswer {
    data class Given(val permission: RadioPermission) : RadioAnswer

    data class Unanswered(val waited: Duration) : RadioAnswer
}

fun radioReadiness(permission: RadioPermission, power: RadioPower): RadioReadiness = when {
    permission != RadioPermission.Allowed -> RadioReadiness.NotAllowed
    power == RadioPower.Off -> RadioReadiness.Off
    else -> RadioReadiness.Ready
}

class RadioSignals(private val permission: () -> RadioPermission) {
    private val power = MutableStateFlow(RadioPower.Settling)

    val powerNow: RadioPower get() = power.value

    fun powered(now: RadioPower) {
        power.value = now
    }

    fun readiness(): RadioReadiness = radioReadiness(permission(), power.value)

    suspend fun settled(within: Duration): RadioReadiness {
        if (permission() == RadioPermission.Allowed) withTimeoutOrNull(within) { power.first { it != RadioPower.Settling } }
        return readiness()
    }

    suspend fun answered(within: Duration): RadioAnswer {
        withTimeoutOrNull(within) { power.first { it != RadioPower.Settling } } ?: return RadioAnswer.Unanswered(within)
        return RadioAnswer.Given(permission())
    }
}
