package app.otto.sims

import java.io.File
import java.nio.file.FileSystemException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

data class TalkLimits(val turns: Int = 12, val ownerWait: Duration = 30.minutes, val lookEvery: Duration = 500.milliseconds)

class MailboxOwner(private val folder: File, private val firstTurn: SimTurn?, private val limits: TalkLimits) : Owner {
    private var turn = 0

    override val waitsForLookups = true

    override suspend fun next(ottoSaid: String?): SimTurn? {
        ottoSaid?.let { WholeFile.write(File(folder, "otto-$turn.txt"), it) }
        if (turn == limits.turns) return null
        turn++
        return firstTurn?.takeIf { turn == 1 } ?: fromMailbox()
    }

    private suspend fun fromMailbox(): SimTurn? {
        val mail = withTimeoutOrNull(limits.ownerWait) { waitForMail() } ?: error("no owner-$turn.txt and no $END came to $folder within ${limits.ownerWait}")
        return when (mail) {
            is Mail.Words -> SimTurn(SimSaid.Words(mail.text), emptyList(), TurnExpect())
            Mail.End -> null
        }
    }

    private suspend fun waitForMail(): Mail {
        while (true) {
            val ended = File(folder, END).exists()
            words()?.let { return Mail.Words(it) }
            if (ended) return Mail.End
            delay(limits.lookEvery)
        }
    }

    private fun words(): String? {
        val file = File(folder, "owner-$turn.txt")
        if (!file.exists()) return null
        return try {
            WholeFile.read(file).trim().ifEmpty { null }
        } catch (stillHeldByItsWriter: FileSystemException) {
            null
        }
    }

    private sealed interface Mail {
        data class Words(val text: String) : Mail

        data object End : Mail
    }

    private companion object {
        const val END = "end.txt"
    }
}
