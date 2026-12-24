package app.otto.sims

import app.otto.anthropic.AnthropicLanguageModel
import app.otto.backend.AppCheck
import app.otto.backend.AppProof
import app.otto.backend.BackendConsultant
import app.otto.backend.BackendInstallRemoval
import app.otto.backend.BackendRefused
import app.otto.backend.BackendRegistration
import app.otto.backend.BackendVoiceKeys
import app.otto.backend.BearerCalls
import app.otto.backend.Http
import app.otto.backend.InstallDevice
import app.otto.backend.InstallToken
import app.otto.backend.Platform
import app.otto.voice.ModelLink
import app.otto.voice.VoiceLog
import java.io.IOException
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class Backend(val http: Http, val url: String) {
    val removal = BackendInstallRemoval(http, url)
}

class PretendPhone(private val backend: Backend, private val models: ModelLink, private val token: InstallTokenFile, work: CoroutineScope, private val secrets: Secrets) {
    private val calls = PretendPhoneCalls(BearerCalls(backend.http, InstallToken(token, work) { throw BackendRefused("a pretend phone registers once") }))
    private val keys = BackendVoiceKeys(calls, backend.url, checkThatSendsNothing(work), work)
    private val consultant = BackendConsultant(calls, backend.url)

    suspend fun register() = withContext(NonCancellable) {
        val registered = BackendRegistration(backend.http, backend.url, InstallDevice.Phone).register()
        secrets.add(registered)
        try {
            token.write(registered)
        } catch (unsaved: IOException) {
            backend.removal.remove(registered)
            throw unsaved
        }
    }

    fun brain(budget: TalkBudget) = Brain(
        AnthropicLanguageModel(MeteredModelLink(models, budget), ::anthropicToken, TimeSource.Monotonic, VoiceLog {}),
        MeteredConsultant(consultant, budget),
    ) { calls.refusal }

    private suspend fun anthropicToken(): String {
        val minted = keys.current()
        listOfNotNull(minted.anthropicToken, minted.cartesiaToken, minted.bedrock?.key).forEach(secrets::add)
        return minted.anthropicToken ?: throw calls.refuse("the backend gave no Anthropic token")
    }

    private fun checkThatSendsNothing(work: CoroutineScope) = AppCheck(
        Http { throw BackendRefused("a pretend phone proves nothing") },
        backend.url,
        Platform.Android,
        { AppProof.Missing("not_the_app", tryAgain = false) },
        work,
        VoiceLog {},
    )
}
