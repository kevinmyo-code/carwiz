package app.otto.voice

import kotlin.concurrent.Volatile
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SetupTrigger { UserTurn, Allowed }

class SetupRetry(private val setup: AdapterSetup) : AdapterSetup {
    private val running = Mutex()
    @Volatile private var owedOnAllow = false
    @Volatile private var owedOnNextTurn = false

    override suspend fun connect(): SetupResult = running.withLock {
        setup.connect().also { owe(it, nextTurn = true) }
    }

    override fun due(trigger: SetupTrigger): Boolean = when (trigger) {
        SetupTrigger.UserTurn -> owedOnNextTurn
        SetupTrigger.Allowed -> owedOnAllow
    }

    override suspend fun owed(trigger: SetupTrigger): SetupResult? = running.withLock {
        if (!due(trigger)) return null
        setup.connect().also { owe(it, nextTurn = false) }
    }

    fun allowed() {
        owedOnNextTurn = owedOnAllow
    }

    fun refused() {
        owedOnNextTurn = false
    }

    fun newCall() {
        owedOnAllow = false
        owedOnNextTurn = false
    }

    private fun owe(result: SetupResult, nextTurn: Boolean) {
        val waits = (result as? SetupResult.Stopped)?.reason?.waitsForPermission == true
        owedOnAllow = waits
        owedOnNextTurn = waits && nextTurn
    }
}
