package app.otto.graph

import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

class AppUpdates(
    private val build: Int,
    private val ports: UpdatePorts,
    private val appShown: Flow<Boolean>,
    busy: Flow<Boolean>,
    private val log: VoiceLog,
) {
    private val due = MutableStateFlow<UpdatePrompt?>(null)

    val prompt: Flow<UpdatePrompt?> = combine(due, busy) { prompt, held -> prompt.takeUnless { held } }.distinctUntilChanged()

    suspend fun run() = appShown.filter { it }.collectLatest { check() }

    fun notNow() {
        val declined = due.value?.takeIf { it.need == UpdateNeed.Recommended } ?: return
        ports.declined.keep(declined.wantedBuild)
        due.value = null
    }

    private suspend fun check() {
        due.value = try {
            ports.wanted.current().promptFor(build, ports.declined.read())?.takeIf { obtainable(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.write("app_update check failed build=$build why=${e::class.simpleName} ${e.message}")
            return
        }
        due.value?.let { log.write("app_update need=${it.need} build=$build wanted=${it.wantedBuild}") }
    }

    private suspend fun obtainable(prompt: UpdatePrompt): Boolean = ports.store.canUpdate(prompt).also { can ->
        if (!can) log.write("app_update need=${prompt.need} build=$build wanted=${prompt.wantedBuild} not shown: the store has no update for this phone")
    }
}
