package app.otto.voice

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

internal object SetupCarryOn {
    suspend fun of(tools: CarTools, turn: ModelMessage.FromUser, checkIn: suspend () -> Unit): ModelMessage.AppRan? {
        val trigger = if (turn is ModelMessage.AppNoticed) SetupTrigger.Allowed else SetupTrigger.UserTurn
        if (!tools.setupDue(trigger)) return null
        val result = coroutineScope {
            val owed = async { tools.setupOwed(trigger) }
            if (withTimeoutOrNull(ModelAndTools.CHECK_IN_AFTER) { owed.join() } == null) checkIn()
            owed.await()
        }
        return result?.let { ModelMessage.AppRan(SetupReport.ranByApp(it)) }
    }
}
