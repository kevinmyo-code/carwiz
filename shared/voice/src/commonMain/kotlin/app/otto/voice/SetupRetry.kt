package app.otto.voice

import kotlin.concurrent.Volatile
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SetupTrigger { UserTurn, Allowed }

class SetupRetry(private val setup: AdapterSetup) : AdapterSetup {
    private val running = Mutex()
    @Volatile private var owedOnAllow = false
    @Volatile private var owedOnNextTurn = false
    @Volatile private var permissionStopped = false

    override suspend fun connect(): SetupResult = running.withLock {
        setup.connect().also { owe(it, nextTurn = true, onAllow = true) }
    }

    override fun due(trigger: SetupTrigger): Boolean = when (trigger) {
        SetupTrigger.UserTurn -> owedOnNextTurn
        SetupTrigger.Allowed -> owedOnAllow
    }

    override suspend fun owed(trigger: SetupTrigger): SetupResult? = running.withLock {
        if (!due(trigger)) return null
        setup.connect().also { owe(it, nextTurn = false, onAllow = trigger != SetupTrigger.Allowed) }
    }

    fun allowed() {
        owedOnAllow = permissionStopped
        owedOnNextTurn = permissionStopped
    }

    fun refused() {
        owedOnNextTurn = false
    }

    fun newCall() {
        owedOnAllow = false
        owedOnNextTurn = false
        permissionStopped = false
    }

    private fun owe(result: SetupResult, nextTurn: Boolean, onAllow: Boolean) {
        val waits = (result as? SetupResult.Stopped)?.reason?.waitsForPermission == true
        permissionStopped = waits
        owedOnAllow = waits && onAllow
        owedOnNextTurn = waits && nextTurn
    }
}
