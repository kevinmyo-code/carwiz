package app.otto.sims

import app.otto.anthropic.AnthropicLanguageModel
import app.otto.voice.LanguageModel
import app.otto.voice.ModelLink
import app.otto.voice.VoiceLog
import java.util.concurrent.TimeUnit
import kotlin.time.TimeSource
import okhttp3.OkHttpClient

object AnthropicHaiku {
    private const val KEY_VARIABLE = "ANTHROPIC_API_KEY"
    private const val CONNECT_S = 10L
    private const val READ_S = 60L

    fun key(task: String): String =
        requireNotNull(System.getenv(KEY_VARIABLE)?.takeIf(String::isNotBlank)) { "set $KEY_VARIABLE in local.properties or the environment, then run ./gradlew :androidApp:$task" }

    fun http(): OkHttpClient = OkHttpClient.Builder().connectTimeout(CONNECT_S, TimeUnit.SECONDS).readTimeout(READ_S, TimeUnit.SECONDS).build()

    fun model(link: ModelLink, key: String): LanguageModel = AnthropicLanguageModel(ApiKeyModelLink(link), { key }, TimeSource.Monotonic, VoiceLog {})
}
