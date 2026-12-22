package app.otto.graph

import app.otto.backend.InstallRemoval
import app.otto.backend.InstallToken
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.concurrent.Volatile
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class DataDeletion(
    private val token: InstallToken,
    private val server: InstallRemoval,
    private val phone: PhoneData,
    private val unsent: UnsentUploads,
    private val callRunning: () -> Boolean,
    private val onAnAccount: StateFlow<Boolean?>,
    private val log: DebugLog,
    private val io: CoroutineDispatcher,
) {
    private sealed interface Stored {
        data class Token(val value: String) : Stored

        data object None : Stored

        data object Unreadable : Stored
    }

    @Volatile private var onAnAccountBeforeAnUnfinishedDelete = false

    suspend fun accountKeepsCopy(): Boolean = onAnAccountBeforeAnUnfinishedDelete || onAnAccount.filterNotNull().first()

    suspend fun delete(): DeletionEnd = unsent.held {
        val accountKeeps = accountKeepsCopy()
        deleteNow(accountKeeps).also { end -> onAnAccountBeforeAnUnfinishedDelete = accountKeeps && end is DeletionEnd.NotDone.PhoneNotCleared }
    }

    private suspend fun deleteNow(accountKeeps: Boolean): DeletionEnd {
        if (callRunning()) return DeletionEnd.NotDone.CallRunning
        val read = attempt("install token not read") { token.stored()?.let(Stored::Token) ?: Stored.None } ?: Stored.Unreadable
        val stored = when (read) {
            is Stored.Token -> read.value
            Stored.None -> null
            Stored.Unreadable -> return DeletionEnd.NotDone.TokenUnreadable
        }
        val server = removedFromServer(stored) ?: return DeletionEnd.NotDone.ServerNotReached
        if (!phone.delete()) {
            unsent.withhold()
            return DeletionEnd.NotDone.PhoneNotCleared(server)
        }
        val forgotten = attempt("old install token not cleared") { token.forget() } != null
        if (forgotten) attempt("fresh install not registered, the next call registers it") { token.value() }
        return DeletionEnd.Deleted(server, oldTokenKept = !forgotten && server == ServerPart.Deleted, accountKeepsCopy = accountKeeps)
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
