package app.otto.sims

class SimGauges(private val steady: Map<SimPid, List<Double>>) {
    private var shown = steady
    private val reads = mutableMapOf<SimPid, Int>()

    val pids: Set<SimPid> get() = steady.keys

    @Synchronized
    fun show(step: Map<SimPid, List<Double>>) {
        shown = steady + step
    }

    @Synchronized
    fun read(pid: SimPid): Double? = shown[pid]?.let { values ->
        val read = reads.getOrDefault(pid, 0)
        reads[pid] = read + 1
        values[read % values.size]
    }
}
