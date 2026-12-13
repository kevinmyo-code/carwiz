package app.otto.privacy

import app.otto.backend.InstallRemoval
import app.otto.backend.InstallToken
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import java.io.IOException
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
) {
    suspend fun delete(): DeletionEnd {
        if (callRunning()) return DeletionEnd.NotDone.CallRunning
        if (!removedFromServer()) return DeletionEnd.NotDone.ServerNotReached
        if (!phone.delete()) return DeletionEnd.NotDone.PhoneNotCleared
        token.forget()
        registerFresh()
        return DeletionEnd.Deleted
    }

    private suspend fun removedFromServer(): Boolean = try {
        withContext(io) { token.stored()?.let(server::remove) }
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "delete my data: server not reached: ${e::class.simpleName}")
        false
    }

    private suspend fun registerFresh() {
        try {
            withContext(io) { token.value() }
        } catch (e: IOException) {
            log.write(LogTopic.Garage, "delete my data: fresh install not registered, the next call registers it: ${e::class.simpleName}")
        }
    }
}
