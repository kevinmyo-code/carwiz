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
    private val declined = MutableStateFlow(ports.declined.read())

    val prompt: Flow<UpdatePrompt?> =
        combine(due, declined, busy) { prompt, declined, held -> prompt.takeUnless { held || it?.isDeclined(declined) == true } }.distinctUntilChanged()

    suspend fun run() = appShown.filter { it }.collectLatest { due.value = check() }

    fun notNow() {
        val refused = due.value?.takeIf { it.need == UpdateNeed.Recommended } ?: return
        ports.declined.keep(refused.wantedBuild)
        declined.value = refused.wantedBuild
    }

    private suspend fun check(): UpdatePrompt? = try {
        ports.wanted.current().promptFor(build)?.takeIf { obtainable(it) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write("app_update check failed build=$build why=${e::class.simpleName} ${e.message}")
        null
    }

    private suspend fun obtainable(prompt: UpdatePrompt): Boolean = ports.store.canUpdate(prompt).also { can ->
        log.write("app_update need=${prompt.need} build=$build wanted=${prompt.wantedBuild} store_has_it=$can")
    }
}
