package app.otto.sims

import app.otto.gemini.GeminiLanguageModel
import app.otto.gemini.GeminiRoute
import app.otto.gemini.OkHttpGeminiStream
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient

class SimulateCalls {
    @Test
    fun runsEveryScenarioAgainstGemini() = runBlocking {
        val key = requireNotNull(System.getenv(KEY_VARIABLE)?.takeIf(String::isNotBlank)) { "set GEMINI_API_KEY in local.properties, then run ./gradlew :androidApp:simulateCalls" }
        val runs = System.getProperty(RUNS_PROPERTY)?.toInt() ?: DEFAULT_RUNS
        val wanted = System.getProperty(SCENARIOS_PROPERTY).orEmpty().split(',').filter(String::isNotBlank)
        val out = File(requireNotNull(System.getProperty(OUT_PROPERTY)) { "run it with ./gradlew :androidApp:simulateCalls" })
        val scenarios = SimScenarios.all().filter { wanted.isEmpty() || it.name in wanted }
        require(scenarios.isNotEmpty()) { "no scenario named ${wanted.joinToString()}" }
        out.deleteRecursively()
        out.mkdirs()
        val http = OkHttpClient.Builder().connectTimeout(CONNECT_S, TimeUnit.SECONDS).readTimeout(READ_S, TimeUnit.SECONDS).build()
        val route = GeminiRoute.Direct(key)
        val parallel = Semaphore(System.getProperty(PARALLEL_PROPERTY)?.toInt() ?: DEFAULT_PARALLEL)
        val records = scenarios.flatMap { scenario -> (1..runs).map { run -> scenario to run } }.map { (scenario, run) ->
            async {
                parallel.withPermit {
                    val record = try {
                        SimWorld(scenario).call(GeminiLanguageModel(OkHttpGeminiStream(http, route) {}))
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (trouble: Exception) {
                        SimRecord(null, emptyList(), emptyList(), trouble = "the run stopped: $trouble")
                    }
                    File(out, "${scenario.name}-$run.json").writeText(record.json().toString())
                    println(runLine(scenario.name, run, runs, record))
                    Triple(scenario, run, record)
                }
            }
        }.awaitAll()
        val report = SimReport(runs, records.groupBy({ it.first }, { it.third }))
        File(out, "report.md").writeText(report.markdown())
        println(report.markdown())
        assertTrue(report.short().isEmpty(), "below their pass threshold: ${report.short().joinToString()}")
    }

    private fun runLine(name: String, run: Int, runs: Int, record: SimRecord): String {
        val calls = record.turns.joinToString(" | ") { turn -> turn.calls.joinToString(",") { it.name }.ifEmpty { "-" } }
        val verdict = if (record.passed) "PASS" else "FAIL ${record.failures.joinToString("; ")}"
        return "$name run $run/$runs $verdict  tools[$calls]  ${record.turns.lastOrNull()?.reply.orEmpty().take(REPLY_SHOWN)}"
    }

    companion object {
        const val KEY_VARIABLE = "OTTO_SIM_GEMINI_KEY"
        const val RUNS_PROPERTY = "otto.sims.runs"
        const val SCENARIOS_PROPERTY = "otto.sims.only"
        const val PARALLEL_PROPERTY = "otto.sims.parallel"
        const val OUT_PROPERTY = "otto.sims.out"
        private const val DEFAULT_RUNS = 5
        private const val DEFAULT_PARALLEL = 4
        private const val CONNECT_S = 10L
        private const val READ_S = 60L
        private const val REPLY_SHOWN = 100
    }
}
