package app.otto.sims

import app.otto.voice.OkHttpModelLink
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.runBlocking

class TalkToOtto {
    @Test
    fun aLiveOwnerTalksToOttoInEveryScenario() = runBlocking {
        val scenarios = SimScenarios.chosen(ownerIsLive = true)
        val out = File(requireNotNull(System.getProperty(OUT_PROPERTY)) { "run it with ./gradlew :androidApp:$TASK" })
        val defaults = TalkLimits()
        val limits = TalkLimits(
            turns = System.getProperty(TURNS_PROPERTY)?.toInt() ?: defaults.turns,
            ownerWait = System.getProperty(WAIT_PROPERTY)?.toInt()?.minutes ?: defaults.ownerWait,
        )
        val meter = SpendMeter(NanoUsd.ofUsd(System.getProperty(CAP_PROPERTY)?.toDouble() ?: DEFAULT_CAP_USD))
        val talks = if (System.getProperty(SCRIPTED_PROPERTY) == null) paid(out, meter, limits) else scripted(out, meter, limits)
        val records = talks.all(scenarios, System.getProperty(PARALLEL_PROPERTY)?.toInt() ?: scenarios.size)
        println("${meter.spent} of ${meter.cap} spent. The records and the mailboxes are in $out")
        val stopped = records.mapNotNull { it.trouble }
        assertTrue(stopped.isEmpty(), "${stopped.size} of ${records.size} talks stopped early; see over.txt in their mailboxes")
    }

    private fun scripted(out: File, meter: SpendMeter, limits: TalkLimits) =
        OttoTalks(out, meter, limits, key = null) { scenario, _ -> Brain(EchoModel, SimConsultant(scenario.consult)) }

    private fun paid(out: File, meter: SpendMeter, limits: TalkLimits): OttoTalks {
        val key = AnthropicHaiku.key(TASK)
        val consult = OpusConsult.fromBackend()
        val http = AnthropicHaiku.http()
        val haikuLink = OkHttpModelLink(http)
        val opusLink = OkHttpModelLink(http.newBuilder().connectTimeout(consult.openTimeoutS, TimeUnit.SECONDS).readTimeout(consult.readTimeoutS, TimeUnit.SECONDS).build())
        return OttoTalks(out, meter, limits, key) { _, budget ->
            Brain(AnthropicHaiku.model(MeteredModelLink(haikuLink, budget), key), OpusConsultant(opusLink, key, consult, budget))
        }
    }

    private companion object {
        const val TASK = "talkToOtto"
        const val OUT_PROPERTY = "otto.talk.out"
        const val TURNS_PROPERTY = "otto.talk.turns"
        const val WAIT_PROPERTY = "otto.talk.waitMinutes"
        const val CAP_PROPERTY = "otto.talk.capUsd"
        const val PARALLEL_PROPERTY = "otto.talk.parallel"
        const val SCRIPTED_PROPERTY = "otto.talk.scripted"
        const val DEFAULT_CAP_USD = 0.25
    }
}
