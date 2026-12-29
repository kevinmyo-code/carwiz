package app.otto.graph

import app.otto.garage.TextFile
import app.otto.voice.Feedback
import app.otto.voice.FeedbackBox
import app.otto.voice.FeedbackSent
import app.otto.voice.ReportPost
import app.otto.voice.ReportServer
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class ReportOutbox(private val server: ReportServer, private val file: TextFile, private val now: () -> Instant, private val log: VoiceLog) : FeedbackBox {
    private val filing = Mutex()
    private val posting = Mutex()
    private val waits = MutableStateFlow(true)

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun send(feedback: Feedback): FeedbackSent {
        val report = UnsentReport.of(Uuid.random().toString(), now(), feedback)
        var open = true
        try {
            val saved = filed("save") { it + report }
            val answer = answerWithin { posting.withLock { server.post(report.id, feedback) } }
            if (answer !is ReportPost.NotNow) open = !filed("drop") { it.filterNot(report::isSame) }
            return when (answer) {
                ReportPost.Kept -> FeedbackSent.Sent
                is ReportPost.Refused -> FeedbackSent.Failed(answer.cause)
                is ReportPost.NotNow -> if (saved) FeedbackSent.Saved else FeedbackSent.Failed(answer.cause)
            }
        } finally {
            if (open) waits.value = true
        }
    }

    suspend fun run() {
        waits.value = true
        while (true) {
            waits.first { it }
            var pause = FIRST_PAUSE
            while (!emptied()) {
                delay(pause)
                pause = (pause * 2).coerceAtMost(LONGEST_PAUSE)
            }
        }
    }

    suspend fun <T> held(work: suspend () -> T): T = posting.withLock { work() }

    suspend fun forget() = filing.withLock { file.write("") }

    private suspend fun emptied(): Boolean {
        waits.value = false
        return posting.withLock { unsent()?.all { delivered(it) } ?: false }
    }

    private suspend fun delivered(report: UnsentReport): Boolean {
        val answer = if (report.age(now()) > KEPT_FOR) ReportPost.Refused(TOO_OLD) else answerWithin { server.post(report.id, report.feedback()) }
        log.write("unsent report type=${report.type} answer=${answer.logged()}")
        if (answer is ReportPost.NotNow) return false
        return filed("drop") { it.filterNot(report::isSame) }
    }

    private fun ReportPost.logged(): String = when (this) {
        ReportPost.Kept -> "sent"
        is ReportPost.Refused -> "refused cause=$cause"
        is ReportPost.NotNow -> "not_now cause=$cause"
    }

    private suspend fun answerWithin(post: suspend () -> ReportPost): ReportPost = try {
        withTimeoutOrNull(ANSWER_WITHIN) { post() } ?: ReportPost.NotNow(TIMED_OUT)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failed: Exception) {
        ReportPost.NotNow(failed::class.simpleName ?: "Exception")
    }

    private suspend fun filed(what: String, change: (List<UnsentReport>) -> List<UnsentReport>): Boolean = try {
        edit(change)
        true
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failed: Exception) {
        log.write("unsent report file failed what=$what cause=${failed::class.simpleName}")
        false
    }

    private suspend fun unsent(): List<UnsentReport>? {
        var held: List<UnsentReport>? = null
        filed("read") { saved -> saved.also { held = it } }
        return held
    }

    private suspend fun edit(change: (List<UnsentReport>) -> List<UnsentReport>) = filing.withLock {
        val before = read()
        val after = change(before)
        if (after != before) file.write(if (after.isEmpty()) "" else Json.encodeToString(after))
    }

    private suspend fun read(): List<UnsentReport> {
        val text = file.read()?.takeIf(String::isNotBlank) ?: return emptyList()
        return try {
            Json.decodeFromString(text)
        } catch (unreadable: SerializationException) {
            log.write("unsent reports unreadable cause=${unreadable::class.simpleName}")
            emptyList()
        }
    }

    companion object {
        const val FOLDER = "reports"
        const val FILE = "unsent.json"
        val KEPT_FOR: Duration = 30.days
        val ANSWER_WITHIN = 7.seconds
        val FIRST_PAUSE = 30.seconds
        val LONGEST_PAUSE = 1.hours
        private const val TIMED_OUT = "timed_out"
        private const val TOO_OLD = "too_old"
    }
}
