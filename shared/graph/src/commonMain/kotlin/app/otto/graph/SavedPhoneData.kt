package app.otto.graph

import app.otto.garage.CrashKeeper
import app.otto.garage.DriveBook
import app.otto.garage.SavedGarage
import app.otto.garage.SavedHold
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.voice.CallHistory
import app.otto.voice.CallMemory
import kotlin.coroutines.cancellation.CancellationException

class SavedPhoneData(
    letGo: suspend () -> Unit,
    forgetCheckedCar: () -> Unit,
    hold: SavedHold,
    garage: SavedGarage,
    memory: CallMemory,
    history: CallHistory,
    drives: DriveBook,
    crashes: CrashKeeper,
    unsentReports: ReportOutbox,
    forgetAccount: suspend () -> Unit,
    own: OwnFiles,
    private val log: DebugLog,
) : PhoneData {
    private val steps: List<EraseStep> = listOf(
        EraseStep("adapter link", letGo),
        EraseStep("checked car") { forgetCheckedCar() },
        EraseStep("held adapter") { hold.write(null) },
        EraseStep("garage") { garage.erase() },
        EraseStep("memory") { check(memory.wipe()) { "memory not deleted" } },
        EraseStep("past calls") { check(history.deleteAll()) { "past calls not deleted" } },
        EraseStep("drives") { drives.forgetAll() },
        EraseStep("crash report") { crashes.forget() },
        EraseStep("unsent reports") { unsentReports.forget() },
        EraseStep("account", forgetAccount),
    ) + own.steps + EraseStep("debug log", own.clearDebugLog)

    override suspend fun delete(): Boolean {
        val failed = steps.mapNotNull { failure(it) }
        if (failed.isNotEmpty()) log.write(LogTopic.Garage, "delete my data: not deleted: ${failed.joinToString()}")
        return failed.isEmpty()
    }

    private suspend fun failure(step: EraseStep): String? = try {
        step.erase()
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        "${step.name} (${e::class.simpleName})"
    }
}
