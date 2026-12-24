package app.otto.sims

import app.otto.anthropic.MessagesRequest
import app.otto.voice.OkHttpModelLink
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class SimulateCalls {
    @Test
    fun runsEveryScenarioAgainstHaikuAtAnthropic() = runBlocking {
        val key = AnthropicHaiku.key("simulateCalls")
        val runs = System.getProperty(RUNS_PROPERTY)?.toInt() ?: DEFAULT_RUNS
        val out = File(requireNotNull(System.getProperty(OUT_PROPERTY)) { "run it with ./gradlew :androidApp:simulateCalls" })
        val scenarios = SimScenarios.chosen()
        out.deleteRecursively()
        out.mkdirs()
        val link = OkHttpModelLink(AnthropicHaiku.http())
        val parallel = Semaphore(System.getProperty(PARALLEL_PROPERTY)?.toInt() ?: DEFAULT_PARALLEL)
        val records = scenarios.flatMap { scenario -> (1..runs).map { run -> scenario to run } }.map { (scenario, run) ->
            async {
                parallel.withPermit {
                    val record = try {
                        SimWorld(scenario).call(AnthropicHaiku.model(link, key))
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
        val report = SimReport(MessagesRequest.MODEL, runs, records.groupBy({ it.first }, { it.third }))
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
        const val RUNS_PROPERTY = "otto.sims.runs"
        const val PARALLEL_PROPERTY = "otto.sims.parallel"
        const val OUT_PROPERTY = "otto.sims.out"
        private const val DEFAULT_RUNS = 3
        private const val DEFAULT_PARALLEL = 4
        private const val REPLY_SHOWN = 100
    }
}
