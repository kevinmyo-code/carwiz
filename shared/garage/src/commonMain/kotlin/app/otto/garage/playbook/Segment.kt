package app.otto.garage.playbook

import app.otto.obd.LivePid
import kotlin.time.Duration

sealed interface Segment {
    val rpm: OpenEndRange<Double>
    val holdFor: Duration
    val parked: Boolean

    data class Idle(override val rpm: OpenEndRange<Double>, override val holdFor: Duration) : Segment {
        override val parked = true
    }

    data class ParkedRev(override val rpm: OpenEndRange<Double>, override val holdFor: Duration) : Segment {
        override val parked = true
    }

    data class Steady(override val rpm: OpenEndRange<Double>, override val holdFor: Duration) : Segment {
        override val parked = false
    }
}

internal fun Segment.accepts(frame: Frame): Boolean =
    frame[LivePid.EngineSpeed] in rpm && (!parked || frame[LivePid.VehicleSpeed] == 0.0)
