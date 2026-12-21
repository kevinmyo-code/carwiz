package app.otto.privacy

import app.otto.backend.InstallRemoval
import app.otto.backend.InstallToken
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DataDeletion(
    private val token: InstallToken,
    private val server: InstallRemoval,
    private val phone: PhoneData,
    private val callRunning: () -> Boolean,
    private val log: DebugLog,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val uploadsHeld: suspend (suspend () -> DeletionEnd) -> DeletionEnd = { it() },
    private val withholdUnsent: suspend () -> Boolean = { true },
) {
    private sealed interface Stored {
        data class Token(val value: String) : Stored

        data object None : Stored

        data object Unreadable : Stored
    }

    suspend fun delete(accountKeepsCopy: Boolean): DeletionEnd = uploadsHeld { deleteNow(accountKeepsCopy) }

    private suspend fun deleteNow(accountKeepsCopy: Boolean): DeletionEnd {
        if (callRunning()) return DeletionEnd.NotDone.CallRunning
        val read = attempt("install token not read") { token.stored()?.let(Stored::Token) ?: Stored.None } ?: Stored.Unreadable
        val stored = when (read) {
            is Stored.Token -> read.value
            Stored.None -> null
            Stored.Unreadable -> return DeletionEnd.NotDone.TokenUnreadable
        }
        val server = removedFromServer(stored) ?: return DeletionEnd.NotDone.ServerNotReached
        if (!phone.delete()) {
            withholdUnsent()
            return DeletionEnd.NotDone.PhoneNotCleared(server)
        }
        val forgotten = attempt("old install token not cleared") { token.forget() } != null
        if (forgotten) attempt("fresh install not registered, the next call registers it") { token.value() }
        return DeletionEnd.Deleted(server, oldTokenKept = !forgotten && server == ServerPart.Deleted, accountKeepsCopy = accountKeepsCopy)
    }

    private suspend fun removedFromServer(stored: String?): ServerPart? {
        if (stored == null) return ServerPart.NoInstallKnown
        return attempt("server not reached") {
            server.remove(stored)
            ServerPart.Deleted
        }
    }

    private suspend fun <T : Any> attempt(failure: String, work: suspend () -> T): T? = try {
        withContext(io) { work() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "delete my data: $failure: ${e::class.simpleName}")
        null
    }
}
