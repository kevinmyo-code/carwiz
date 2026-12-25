package app.otto.garage

class StandingConnect(
    private val radio: StandingRadio,
    private val taken: (String) -> Boolean,
    private val arrived: (String) -> Unit,
) {
    private var wanted = emptySet<String>()
    private val placed = mutableSetOf<String>()
    private val up = mutableSetOf<String>()
    private var on = false
    private val failuresInReach = mutableMapOf<String, Int>()

    fun standFor(addresses: Set<String>) {
        failuresInReach.keys.retainAll(addresses.intersect(wanted))
        wanted = addresses
        placed.filter { it !in addresses }.forEach(::drop)
        addresses.forEach(::place)
    }

    fun restored(address: String) {
        placed += address
    }

    fun powered(isOn: Boolean) {
        on = isOn
        if (isOn) return wanted.forEach(::place)
        placed.clear()
        up.clear()
        failuresInReach.clear()
    }

    fun connected(address: String) {
        if (taken(address)) return
        if (address !in placed) return radio.cancel(address)
        up += address
        if (address in wanted && failuresOf(address) < FAILURES_IN_REACH) arrived(address)
    }

    fun refused(address: String) {
        if (taken(address)) return
        placed -= address
        if (address !in wanted) return
        failuresInReach[address] = failuresOf(address) + 1
        if (failuresOf(address) < FAILURES_IN_REACH) place(address)
    }

    fun disconnected(address: String) {
        if (up.remove(address)) failuresInReach.remove(address)
        place(address)
    }

    fun attemptEnded(address: String, inReach: Boolean) {
        placed -= address
        up -= address
        if (inReach) failuresInReach[address] = failuresOf(address) + 1 else failuresInReach.remove(address)
        place(address)
    }

    private fun failuresOf(address: String): Int = failuresInReach[address] ?: 0

    private fun place(address: String) {
        if (address !in wanted || !on || address in up || taken(address)) return
        placed += address
        radio.connect(address)
    }

    private fun drop(address: String) {
        placed -= address
        up -= address
        if (!taken(address)) radio.cancel(address)
    }

    private companion object {
        const val FAILURES_IN_REACH = 3
    }
}
