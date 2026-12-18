package app.otto.garage.playbook

import app.otto.obd.LivePid
import app.otto.obd.LiveUnit

internal sealed class SensorPair(val bank: Int, val front: LivePid, val rear: LivePid) {
    val pids = setOf(front, rear)

    abstract fun finding(steady: List<Frame>): CatalystFinding

    abstract fun measured(steady: List<Frame>): List<Measure>

    protected fun rearSwing(steady: List<Frame>): SensorSwing = swing(steady.map { it[rear] })

    class Narrowband(bank: Int, front: LivePid, rear: LivePid) : SensorPair(bank, front, rear) {
        private fun read(steady: List<Frame>) = CatalystRead(swing(steady.map { it[front] }), rearSwing(steady))

        override fun finding(steady: List<Frame>) = catalystFinding(read(steady))

        override fun measured(steady: List<Frame>): List<Measure> = read(steady).let { read ->
            listOf(
                Measure("front oxygen sensor swing", read.front.spread, LiveUnit.Volts),
                Measure("rear oxygen sensor swing", read.rear.spread, LiveUnit.Volts),
                Measure("front sensor crossings of $SWITCH_VOLTS V", read.front.crossings.toDouble(), null),
                Measure("rear sensor crossings of $SWITCH_VOLTS V", read.rear.crossings.toDouble(), null),
            )
        }
    }

    class Wideband(bank: Int, front: LivePid, rear: LivePid) : SensorPair(bank, front, rear) {
        private fun read(steady: List<Frame>) = WidebandCatalystRead(spread(steady.map { it[front] }), rearSwing(steady))

        override fun finding(steady: List<Frame>) = widebandCatalystFinding(read(steady))

        override fun measured(steady: List<Frame>): List<Measure> = read(steady).let { read ->
            listOf(
                Measure("front wideband sensor lambda swing", read.frontLambdaSpread, LiveUnit.Lambda),
                Measure("rear oxygen sensor swing", read.rear.spread, LiveUnit.Volts),
                Measure("rear sensor crossings of $SWITCH_VOLTS V", read.rear.crossings.toDouble(), null),
            )
        }
    }
}
