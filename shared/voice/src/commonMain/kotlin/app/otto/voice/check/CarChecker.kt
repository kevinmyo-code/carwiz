package app.otto.voice.check

import app.otto.model.Vin
import app.otto.model.VinText
import app.otto.voice.GuestBook
import app.otto.voice.GuestCar
import app.otto.voice.GuestChecklist
import app.otto.voice.GuestRead
import app.otto.voice.GuestReads
import app.otto.voice.GuestReason
import app.otto.voice.GuestScan
import app.otto.voice.GuestVin
import app.otto.voice.KnowledgeLookup
import app.otto.voice.KnownIssues
import app.otto.voice.NextGuest
import app.otto.voice.SetupStop
import app.otto.voice.VehicleKey
import app.otto.voice.VehicleKnowledge
import app.otto.voice.VinLookup
import app.otto.voice.VinLookupProblem
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class CarChecker(
    private val scope: CoroutineScope,
    private val reads: GuestReads,
    private val knowledge: VehicleKnowledge,
    private val log: VoiceLog,
) : GuestBook {
    private val current = MutableStateFlow<CarCheck>(CarCheck.Asking())

    val state: StateFlow<CarCheck> = current.asStateFlow()

    init {
        scope.launch {
            current.map { ((it as? CarCheck.Known)?.model as? ModelRecord.Looking)?.vehicle }.distinctUntilChanged().collectLatest { vehicle ->
                if (vehicle != null) keepRecord(modelRecord(vehicle, answered(vehicle)))
            }
        }
    }

    override val guest: GuestCar get() = current.value.guestTold

    override fun change(edit: (GuestCar) -> NextGuest): NextGuest {
        while (true) {
            val now = current.value
            val next = edit(now.guestTold)
            if (current.compareAndSet(now, if (next.sameCar) now.learned(next.car) else now.newTurn(next.car))) return next
        }
    }

    fun startWith(scan: GuestScan): GuestCar = change { NextGuest(GuestCar.NoDetails.scanned(scan), sameCar = false) }.car

    fun type(text: String) = unlessBusy { it.typing(VinEntry(text)) }

    fun pick(reason: GuestReason) = unlessBusy { check ->
        when (check) {
            is CarCheck.Asking -> check.copy(reason = reason, reasonSaid = true)
            is CarCheck.Known -> check.copy(guest = check.guest.copy(reason = reason))
        }
    }

    fun fixVin() = unlessBusy { check ->
        (check as? CarCheck.Known)?.guest?.given?.let { check.copy(entry = VinEntry(it.vin.value)) } ?: check
    }

    fun keepVin() = unlessBusy { check ->
        if (check is CarCheck.Known && check.guest.vin != null) check.copy(entry = null) else check
    }

    fun lookUp() {
        val check = current.value
        val text = check.entry?.text ?: return
        when (val typed = VinText.read(text)) {
            VinText.Blank -> Unit
            is VinText.NotAVin -> refuse(text, typed)
            is VinText.Valid -> scope.launch { lookUp(typed.vin, check.turn) }
        }
    }

    fun lookUpAgain() {
        val check = current.value as? CarCheck.Known ?: return
        val vin = check.guest.vin?.vin ?: return
        scope.launch { lookUp(vin, check.turn) }
    }

    fun askModelAgain() = current.update { check ->
        val failed = (check as? CarCheck.Known)?.model as? ModelRecord.Failed
        if (check is CarCheck.Known && failed != null) check.copy(model = ModelRecord.Looking(failed.vehicle)) else check
    }

    fun read() {
        val check = current.value
        if (check.step is CheckStep.LastInOwnCar) reads.confirmInGuest()
        val text = check.entry?.text.orEmpty()
        when (val typed = VinText.read(text)) {
            VinText.Blank -> scope.launch { readCar(check.turn) }
            is VinText.NotAVin -> refuse(text, typed)
            is VinText.Valid -> scope.launch { if (lookUp(typed.vin, check.turn)) readCar(check.turn) }
        }
    }

    fun closeNotice() = unlessBusy { it.doing(CheckStep.Waiting) }

    fun startOver() = current.update { CarCheck.Asking(it.turn + 1) }

    private fun refuse(text: String, typed: VinText.NotAVin) = unlessBusy { it.typing(VinEntry(text, VinTrouble.NotAVin(typed.characters))) }

    private suspend fun lookUp(vin: Vin, turn: Int): Boolean {
        val looking = CheckStep.LookingUp(vin)
        begin(turn, looking) ?: return false
        val found = withTimeoutOrNull(LOOK_UP_WITHIN) { reads.lookUp(vin) } ?: GuestVin.LookedUp(vin, VinLookup.Failed(VinLookupProblem.TooSlow))
        log.write("car check: vin lookup=${found.outcome()}")
        val landed = finish(turn, looking) { check ->
            when (found) {
                is GuestVin.LookedUp -> check.lookedUp(found)
                is GuestVin.OwnCar -> check.typing(VinEntry(vin.value, VinTrouble.OwnCar(found.id, found.name))).doing(CheckStep.Waiting)
            }
        }
        return landed && found is GuestVin.LookedUp
    }

    private suspend fun readCar(turn: Int) {
        val checked = begin(turn, CheckStep.Reading) ?: return
        val read = heard(checked.reason.checklist)
        log.write("car check: read=${read::class.simpleName}")
        finish(turn, CheckStep.Reading) { check ->
            when (read) {
                is GuestRead.Read -> check.holding(check.guestChecked.scanned(read.scan))
                is GuestRead.OwnCar -> check.doing(CheckStep.ReadOwnCar(read.id, read.car))
                is GuestRead.LastInOwnCar -> check.doing(CheckStep.LastInOwnCar(read.car))
                is GuestRead.Stopped -> check.doing(if (read.reason == SetupStop.SearchDismissed) CheckStep.Waiting else CheckStep.ReadStopped(read.reason))
                is GuestRead.StillTrying -> error("a read that is still going was taken as its end")
            }
        }
    }

    private suspend fun heard(checklist: GuestChecklist): GuestRead {
        while (true) {
            val read = try {
                reads.read(checklist)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failed: Exception) {
                log.write("car check: read failed ${failed::class.simpleName}")
                GuestRead.Stopped(SetupStop.CodesNotRead)
            }
            if (read !is GuestRead.StillTrying) return read
        }
    }

    private fun begin(turn: Int, step: CheckStep): CarCheck? {
        while (true) {
            val now = current.value
            if (now.turn != turn || now.step.isBusy) return null
            if (current.compareAndSet(now, now.doing(step))) return now
        }
    }

    private fun finish(turn: Int, step: CheckStep, end: (CarCheck) -> CarCheck): Boolean {
        while (true) {
            val now = current.value
            if (now.turn != turn || now.step != step) return false
            if (current.compareAndSet(now, end(now))) return true
        }
    }

    private fun unlessBusy(change: (CarCheck) -> CarCheck) = current.update { if (it.step.isBusy) it else change(it) }

    private suspend fun answered(vehicle: VehicleKey): KnowledgeLookup? = withTimeoutOrNull(MODEL_WITHIN) {
        var answer = knowledge.lookUp(vehicle)
        while (answer == KnowledgeLookup.Loading) {
            delay(KnownIssues.ASK_AGAIN_AFTER)
            answer = knowledge.lookUp(vehicle)
        }
        answer
    }

    private fun keepRecord(record: ModelRecord) = current.update { check ->
        if (check is CarCheck.Known && check.model is ModelRecord.Looking && check.model.vehicle == record.vehicle) check.copy(model = record) else check
    }

    private fun GuestVin.outcome(): String = when (this) {
        is GuestVin.OwnCar -> "own_car"
        is GuestVin.LookedUp -> when (lookup) {
            is VinLookup.Decoded -> "decoded"
            VinLookup.UnknownVin -> "unknown"
            is VinLookup.Failed -> "failed"
        }
    }

    private companion object {
        val LOOK_UP_WITHIN = 20.seconds
        val MODEL_WITHIN = 60.seconds
    }
}
