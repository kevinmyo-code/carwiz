package app.otto.voice

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

internal object SetupCarryOn {
    suspend fun of(tools: CarTools, turn: ModelMessage.FromUser, checkIn: suspend () -> Unit): ModelMessage.AppRan? {
        val trigger = if (turn == ModelMessage.AppNoticed.BluetoothAllowed) SetupTrigger.Allowed else SetupTrigger.UserTurn
        if (!tools.setupDue(trigger)) return null
        val result = coroutineScope {
            val owed = async { tools.setupOwed(trigger) }
            checkInIfSlow({ owed.join() }, checkIn)
            owed.await()
        }
        return result?.let { ModelMessage.AppRan(SetupReport.ranByApp(it)) }
    }
}
