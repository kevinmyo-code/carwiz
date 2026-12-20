package app.otto.voice

import kotlin.concurrent.Volatile
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalUuidApi::class)
class AlertCap(private val ledger: AlertLedger, private val scope: CoroutineScope, private val now: () -> Instant = Clock.System::now) {
    @Volatile private var spentOn: LocalDate? = null

    val open: Boolean get() = spentOn != today()

    fun said(log: VoiceLog) {
        val turn = "alert-${Uuid.random()}"
        scope.launch { count(turn, log) }
    }

    private suspend fun count(turn: String, log: VoiceLog) {
        val tally = try {
            ledger.counted(turn)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failed: Exception) {
            log.write("alert_turn count failed why=${failed.message}")
            return
        }
        if (!tally.spent) return
        spentOn = today()
        log.write("alert_turn_limit reached, so alerts post as notifications until midnight UTC")
    }

    private fun today(): LocalDate = now().toLocalDateTime(TimeZone.UTC).date
}
