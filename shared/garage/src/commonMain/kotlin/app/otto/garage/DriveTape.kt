package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal class DriveTape(private val started: Instant, private val start: ComparableTimeMark) {
    private val samples = mutableMapOf<LivePid, MutableList<DriveSample>>()
    private val codesSet = mutableListOf<CodeSet>()
    private var codesAtStart: Set<DtcCode>? = null
    private var lastAnswer = 0
    private var savedAt = start

    var car: CarId? = null
        private set
    var isInAnotherCar = false
        private set

    fun follow(heard: DriveCar): CarId? {
        val before = car
        isInAnotherCar = heard == DriveCar.NotInGarage
        when (heard) {
            is DriveCar.Sure -> car = heard.car
            is DriveCar.Likely -> car = before ?: heard.car
            DriveCar.NotInGarage -> Unit
        }
        return before?.takeIf { it != car }
    }

    fun hear(reading: DriveReading, at: ComparableTimeMark) {
        val secondsIn = (at - start).inWholeSeconds.toInt()
        when (reading) {
            is DriveReading.Live -> reading.values.filterKeys { it in DriveRecorder.RECORDED }.forEach { (pid, value) ->
                samples.getOrPut(pid, ::mutableListOf) += DriveSample(secondsIn, value)
            }
            is DriveReading.Codes -> heardCodes(reading.found.values.flatten().toSet(), secondsIn)
            DriveReading.NoAnswer -> return
        }
        lastAnswer = maxOf(lastAnswer, secondsIn)
    }

    private fun heardCodes(codes: Set<DtcCode>, secondsIn: Int) {
        val before = codesAtStart ?: return run { codesAtStart = codes }
        val known = before + codesSet.map(CodeSet::code)
        codesSet += (codes - known).map { CodeSet(it, started + secondsIn.seconds) }
    }

    fun savedBefore(at: ComparableTimeMark): Boolean = at - savedAt < DriveRecorder.SAVE_EVERY

    fun saved(at: ComparableTimeMark) {
        savedAt = at
    }

    fun drive(car: CarId): RecordedDrive? {
        if (samples.isEmpty() && codesSet.isEmpty()) return null
        return RecordedDrive(car, started, started + lastAnswer.seconds, samples.mapValues { it.value.toList() }, codesSet.toList())
    }
}
