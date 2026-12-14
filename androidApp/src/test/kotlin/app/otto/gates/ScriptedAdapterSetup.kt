package app.otto.gates

import app.otto.voice.AdapterSetup
import app.otto.voice.SetupResult

class ScriptedAdapterSetup(results: List<SetupResult>) : AdapterSetup {
    private val results = ArrayDeque(results)

    val unused: Int get() = results.size

    override suspend fun connect(): SetupResult = checkNotNull(results.removeFirstOrNull()) { "the setup was asked to connect more often than the case scripts" }
}
