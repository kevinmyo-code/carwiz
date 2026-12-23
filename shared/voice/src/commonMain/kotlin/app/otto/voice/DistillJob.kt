package app.otto.voice

import app.otto.model.CarId
import app.otto.model.RepairWorked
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
            pending.forEach { keepAsked(it) }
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
        val cases = call.carId?.let { casesBefore(it, started) }.orEmpty()
        return when (val distilled = ask(call, store.knownFor(call.carId), store.profile.values.map { it.answer }, cases)) {
            is Distilled.Changes -> when (val saved = book.distilled(call, distilled, cars::has)) {
                is DistilSave.Kept -> true.also {
                    distilled.name?.let { keepName(it) }
                    call.carId?.let { car -> keepCases(car, call, distilled) }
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

    private suspend fun keepAsked(started: Instant) {
        val call = (history.calls.value as? PastCalls.Kept)?.calls?.firstOrNull { it.started == started } ?: return
        val car = call.carId ?: return
        val asked = casesBefore(car, started).firstOrNull { case -> case.toAsk && case.done?.let { RepairQuestion.askedIn(call, it) } == true } ?: return
        written("repair question", started) {
            diagnoses.asked(car, started, asked)
            "repair=${asked.repair?.wire}"
        }
    }

    private suspend fun casesBefore(car: CarId, started: Instant): List<RepairCase> = try {
        diagnoses.casesBefore(car, started)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write("diagnoses not read for distil call=${started.toEpochMilliseconds()}: ${e::class.simpleName}")
        emptyList()
    }

    private suspend fun keepCases(car: CarId, call: PastCall, distilled: Distilled.Changes) {
        distilled.repairs.forEach { answer ->
            written("repair answer", call.started) {
                diagnoses.answered(car, call.started, answer)
                "repair=${answer.kind.wire} worked=${answer.worked.wire}"
            }
        }
        val worked = distilled.repairs.filter { it.worked == RepairWorked.Yes }.map { it.case.diagnosis }
        val diagnosis = distilled.diagnosis?.takeUnless { new -> worked.any(new::sameProblemAs) } ?: return
        written("diagnosis", call.started) {
            diagnoses.save(car, call.started, diagnosis, call.appVersion)
            "${diagnosis.symptom?.let { "symptom=${it.wire}" } ?: "codes=${diagnosis.codes.joinToString(",")}"} kinds=${diagnosis.kinds.joinToString(",") { it.wire }}"
        }
    }

    private suspend fun written(what: String, started: Instant, save: suspend () -> String) = try {
        val saved = save()
        log.write("$what saved from distil call=${started.toEpochMilliseconds()} $saved")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write("$what not saved from distil call=${started.toEpochMilliseconds()}: ${e::class.simpleName}")
    }

    private suspend fun ask(call: PastCall, known: List<Remembered>, profile: List<ProfileAnswer>, cases: List<RepairCase>): Distilled = try {
        distiller.distill(call, known, profile, cases)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Distilled.Failed("distiller threw ${e::class.simpleName}")
    }
}
