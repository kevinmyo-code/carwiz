package app.otto.sims

import app.otto.BuildConfig
import app.otto.backend.OkHttpCalls
import app.otto.voice.OkHttpModelLink
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.runBlocking

class TalkToOtto {
    private val http = AnthropicHaiku.http()

    @Test
    fun aLiveOwnerTalksToOttoInEveryScenario() = runBlocking {
        System.getProperty(FORGET_PROPERTY)?.let { return@runBlocking forget(File(it)) }
        val scenarios = SimScenarios.chosen(ownerIsLive = true)
        val out = File(requireNotNull(System.getProperty(OUT_PROPERTY)) { "run it with ./gradlew :androidApp:talkToOtto" })
        val defaults = TalkLimits()
        val limits = TalkLimits(
            turns = System.getProperty(TURNS_PROPERTY)?.toInt() ?: defaults.turns,
            ownerWait = System.getProperty(WAIT_PROPERTY)?.toInt()?.minutes ?: defaults.ownerWait,
        )
        val meter = SpendMeter(NanoUsd.ofUsd(System.getProperty(CAP_PROPERTY)?.toDouble() ?: DEFAULT_CAP_USD))
        val parallel = System.getProperty(PARALLEL_PROPERTY)?.toInt() ?: scenarios.size
        val secrets = Secrets()
        val talks = OttoTalks(out, meter, limits, secrets)
        val records = if (System.getProperty(SCRIPTED_PROPERTY) == null) {
            PretendPhones(out, backend(), OkHttpModelLink(http), secrets).during(scenarios.map { it.name }) { phoneOf ->
                talks.all(scenarios, parallel) { scenario, budget -> phoneOf(scenario.name).brain(budget) }
            }
        } else {
            talks.all(scenarios, parallel) { scenario, _ -> Brain(EchoModel, SimConsultant(scenario.consult)) }
        }
        println("${meter.spent} of ${meter.cap} spent. The records and the mailboxes are in $out")
        assertEveryPhoneIsGone(out)
        val stopped = records.mapNotNull { it.trouble }
        assertTrue(stopped.isEmpty(), "${stopped.size} of ${records.size} talks stopped early; see over.txt in their mailboxes")
    }

    private suspend fun forget(folder: File) {
        require(folder.isDirectory) { "there is no folder $folder" }
        InstallTokenFiles(folder).deleteInstalls(backend().removal)
        assertEveryPhoneIsGone(folder)
    }

    private fun assertEveryPhoneIsGone(folder: File) {
        val left = InstallTokenFiles(folder).left()
        assertTrue(left.isEmpty(), "${left.size} pretend phones may still be on the server: ${left.joinToString()}")
    }

    private fun backend(): Backend {
        require(BuildConfig.OTTO_BACKEND_URL.isNotBlank()) { "set OTTO_BACKEND_URL in local.properties or the environment" }
        return Backend(OkHttpCalls(http), BuildConfig.OTTO_BACKEND_URL)
    }

    private companion object {
        const val OUT_PROPERTY = "otto.talk.out"
        const val FORGET_PROPERTY = "otto.talk.forget"
        const val TURNS_PROPERTY = "otto.talk.turns"
        const val WAIT_PROPERTY = "otto.talk.waitMinutes"
        const val CAP_PROPERTY = "otto.talk.capUsd"
        const val PARALLEL_PROPERTY = "otto.talk.parallel"
        const val SCRIPTED_PROPERTY = "otto.talk.scripted"
        const val DEFAULT_CAP_USD = 0.25
    }
}
