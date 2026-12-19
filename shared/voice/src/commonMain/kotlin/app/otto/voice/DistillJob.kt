package app.otto.voice

import app.otto.model.CarId
import app.otto.model.UserName
import app.otto.voice.demo.NoNameBook
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DistillJob(
    private val book: MemoryBook,
    private val history: CallHistory,
    private val distiller: CallDistiller,
    private val cars: KnownCars,
    private val onACall: () -> Boolean,
    private val log: VoiceLog,
    private val diagnoses: DiagnosisBook,
    private val names: NameBook = NoNameBook,
) {
    private val lock = Mutex()

    suspend fun run() {
        lock.withLock {
            if (history.calls.value == PastCalls.Loading) history.load()
            val pending = book.kept()?.pending ?: return@withLock log.write("distil waits: the memory file is unreadable")
            for (call in pending) {
                if (onACall() || !distil(call)) return@withLock
            }
        }
    }

    private suspend fun distil(started: Instant): Boolean {
        val kept = when (val calls = history.calls.value) {
            is PastCalls.Kept -> calls.calls
            PastCalls.Unreadable, PastCalls.Loading -> return false.also { log.write("distil waits: past calls are unreadable") }
        }
        val call = kept.firstOrNull { it.started == started } ?: return book.skipped(started, MemoryStore.CALL_DELETED)
        if (call.carId?.let { cars.has(it) } == false) {
            return book.skipped(started, MemoryStore.CAR_DELETED).also { log.write("distil skipped call=${started.toEpochMilliseconds()}: its car was deleted") }
        }
        val store = book.kept() ?: return false
        return when (val distilled = ask(call, store.knownFor(call.carId), store.profile.values.map { it.answer })) {
            is Distilled.Changes -> when (val saved = book.distilled(call, distilled, cars::has)) {
                is DistilSave.Kept -> true.also {
                    distilled.name?.let { keepName(it) }
                    call.carId?.let { car -> distilled.diagnosis?.let { keepDiagnosis(car, started, it) } }
                    log.write("distil done call=${started.toEpochMilliseconds()} kept=${saved.gated.kept.size} profile=${saved.gated.profile.size} refused=${saved.gated.refused.joinToString(";").ifEmpty { "none" }}")
                }
                DistilSave.NoLongerPending -> true.also { log.write("distil dropped call=${started.toEpochMilliseconds()}: the call is no longer pending") }
                DistilSave.CarGone -> true.also { log.write("distil dropped call=${started.toEpochMilliseconds()}: its car was deleted") }
                DistilSave.NotSaved -> false
            }
            is Distilled.Retry -> false.also { log.write("distil retry later call=${started.toEpochMilliseconds()} reason=${distilled.reason}") }
            is Distilled.Skipped -> book.skipped(started, distilled.reason).also { log.write("distil skipped call=${started.toEpochMilliseconds()} reason=${distilled.reason}") }
            is Distilled.Failed -> book.failed(started, distilled.reason).also { log.write("distil failed call=${started.toEpochMilliseconds()} reason=${distilled.reason}") }
        }
    }

    private suspend fun keepName(name: UserName) = try {
        names.save(name)
        log.write("user name saved from distil: ${if (name is UserName.Known) "known" else "declined"}")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write("user name not saved from distil: ${e::class.simpleName}")
    }

    private suspend fun keepDiagnosis(car: CarId, started: Instant, diagnosis: CallDiagnosis) = try {
        diagnoses.save(car, started, diagnosis)
        log.write("diagnosis saved from distil call=${started.toEpochMilliseconds()} codes=${diagnosis.codes.joinToString(",")} kinds=${diagnosis.kinds.joinToString(",") { it.wire }}")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write("diagnosis not saved from distil call=${started.toEpochMilliseconds()}: ${e::class.simpleName}")
    }

    private suspend fun ask(call: PastCall, known: List<Remembered>, profile: List<ProfileAnswer>): Distilled = try {
        distiller.distill(call, known, profile)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Distilled.Failed("distiller threw ${e::class.simpleName}")
    }
}
