package app.otto.garage.playbook

import app.otto.garage.CallRead
import app.otto.obd.CylinderMisfires
import app.otto.obd.MonitorTests
import app.otto.obd.Reading

sealed interface MisfireCounts {
    data object NotRead : MisfireCounts

    data object NotReported : MisfireCounts

    data class Reported(val cylinders: List<CylinderMisfires>) : MisfireCounts

    companion object {
        fun of(read: CallRead<MonitorTests>): MisfireCounts {
            val reading = (read as? CallRead.Done)?.reading ?: return NotRead
            val tests = (reading as? Reading.Read)?.value ?: return NotRead
            val cylinders = (tests as? MonitorTests.Results)?.misfires.orEmpty().filter { it.thisDrive != null || it.lastTenAverage != null }
            return if (cylinders.isEmpty()) NotReported else Reported(cylinders)
        }
    }
}
