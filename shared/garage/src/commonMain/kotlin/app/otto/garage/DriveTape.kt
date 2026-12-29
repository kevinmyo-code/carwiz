package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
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
    private var visit: Int? = null
    private var visitBegan = 0

    var car: CarId? = null
        private set
    var newCar: Vin? = null
        private set
    var isInAnotherCar = false
        private set

    fun follow(heard: DriveCar, visit: Int, at: ComparableTimeMark): CarId? {
        if (visit != this.visit) {
            this.visit = visit
            visitBegan = secondsIn(at)
        }
        val before = car
        isInAnotherCar = heard == DriveCar.NotInGarage
        when (heard) {
            is DriveCar.Sure -> {
                car = heard.car
                newCar = null
            }
            is DriveCar.New -> {
                car = null
                newCar = heard.vin
            }
            is DriveCar.Likely -> if (newCar == null) car = before ?: heard.car
            DriveCar.NotInGarage -> Unit
        }
        return before?.takeIf { it != car }
    }

    fun hear(reading: DriveReading, at: ComparableTimeMark) {
        val secondsIn = secondsIn(at)
        when (reading) {
            is DriveReading.Live -> reading.values.filterKeys { it in DriveRecorder.RECORDED }.forEach { (pid, value) ->
                samples.getOrPut(pid, ::mutableListOf) += DriveSample(secondsIn, value)
            }
            is DriveReading.Codes -> heardCodes(reading.found.values.flatten().toSet(), secondsIn)
            DriveReading.NoAnswer -> return
        }
        lastAnswer = maxOf(lastAnswer, secondsIn)
    }

    private fun secondsIn(at: ComparableTimeMark): Int = (at - start).inWholeSeconds.toInt()

    private fun heardCodes(codes: Set<DtcCode>, secondsIn: Int) {
        val before = codesAtStart ?: return run { codesAtStart = codes }
        val known = before + codesSet.map(CodeSet::code)
        codesSet += (codes - known).map { CodeSet(it, started + secondsIn.seconds) }
    }

    fun savedBefore(at: ComparableTimeMark): Boolean = at - savedAt < DriveRecorder.SAVE_EVERY

    fun saved(at: ComparableTimeMark) {
        savedAt = at
    }

    fun beforeThisVisit(): UnfiledDrive? {
        val readings = samples.mapValues { (_, taken) -> taken.filter { it.secondsIn < visitBegan } }.filterValues { it.isNotEmpty() }
        val lasted = readings.values.maxOfOrNull { it.last().secondsIn }?.takeIf { it > 0 } ?: return null
        return UnfiledDrive(started, started + lasted.seconds, readings, codesSet.filter { it.at < started + visitBegan.seconds })
    }

    fun ofThisVisit(): DriveTape {
        if (visitBegan == 0) return this
        val rest = DriveTape(started + visitBegan.seconds, start + visitBegan.seconds)
        samples.forEach { (pid, taken) ->
            val since = taken.filter { it.secondsIn >= visitBegan }.map { it.copy(secondsIn = it.secondsIn - visitBegan) }
            if (since.isNotEmpty()) rest.samples[pid] = since.toMutableList()
        }
        rest.lastAnswer = maxOf(0, lastAnswer - visitBegan)
        rest.visit = visit
        rest.car = car
        rest.newCar = newCar
        rest.isInAnotherCar = isInAnotherCar
        return rest
    }

    fun drive(): UnfiledDrive? {
        if (samples.isEmpty() && codesSet.isEmpty()) return null
        return UnfiledDrive(started, started + lastAnswer.seconds, samples.mapValues { it.value.toList() }, codesSet.toList())
    }
}
