package app.otto.graph

import app.otto.voice.UpdateWaiting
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
    private val checked = MutableStateFlow<UpdateCheck>(UpdateCheck.NotDone)
    private val declined = MutableStateFlow(ports.declined.read())

    val prompt: Flow<UpdatePrompt?> =
        combine(checked, declined, busy) { check, declined, held -> check.due.takeUnless { held || it?.isDeclined(declined) == true } }.distinctUntilChanged()

    val waiting: UpdateWaiting
        get() = when (val check = checked.value) {
            UpdateCheck.NotDone -> UpdateWaiting.NotKnown
            is UpdateCheck.Done -> when (check.due?.need) {
                null -> UpdateWaiting.None
                UpdateNeed.Recommended -> UpdateWaiting.Ready
                UpdateNeed.Required -> UpdateWaiting.Required
            }
        }

    suspend fun run() = appShown.filter { it }.collectLatest { checked.value = check() }

    fun notNow() {
        val refused = checked.value.due?.takeIf { it.need == UpdateNeed.Recommended } ?: return
        ports.declined.keep(refused.wantedBuild)
        declined.value = refused.wantedBuild
    }

    private suspend fun check(): UpdateCheck = try {
        UpdateCheck.Done(ports.wanted.current().promptFor(build)?.takeIf { obtainable(it) })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write("app_update check failed build=$build why=${e::class.simpleName} ${e.message}")
        UpdateCheck.NotDone
    }

    private suspend fun obtainable(prompt: UpdatePrompt): Boolean = ports.store.canUpdate(prompt).also { can ->
        log.write("app_update need=${prompt.need} build=$build wanted=${prompt.wantedBuild} store_has_it=$can")
    }

    private sealed interface UpdateCheck {
        val due: UpdatePrompt?

        data object NotDone : UpdateCheck {
            override val due = null
        }

        data class Done(override val due: UpdatePrompt?) : UpdateCheck
    }
}
