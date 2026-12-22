package app.otto.garage

class StandingConnect(
    private val radio: StandingRadio,
    private val taken: (String) -> Boolean,
    private val arrived: (String) -> Unit,
) {
    private var wanted: String? = null
    private val placed = mutableSetOf<String>()
    private var up: String? = null
    private var on = false
    private var failuresInReach = 0

    fun standFor(address: String?) {
        if (address != wanted) failuresInReach = 0
        wanted = address
        placed.filter { it != address }.forEach(::drop)
        place()
    }

    fun restored(address: String) {
        placed += address
    }

    fun powered(isOn: Boolean) {
        on = isOn
        if (isOn) return place()
        placed.clear()
        up = null
        failuresInReach = 0
    }

    fun connected(address: String) {
        if (taken(address)) return
        if (address !in placed) return radio.cancel(address)
        up = address
        if (address == wanted && failuresInReach < FAILURES_IN_REACH) arrived(address)
    }

    fun refused(address: String) {
        if (taken(address)) return
        placed -= address
        if (address != wanted) return
        if (++failuresInReach < FAILURES_IN_REACH) place()
    }

    fun disconnected(address: String) {
        if (up == address) {
            up = null
            failuresInReach = 0
        }
        place()
    }

    fun attemptEnded(address: String, inReach: Boolean) {
        placed -= address
        if (up == address) up = null
        failuresInReach = if (inReach) failuresInReach + 1 else 0
        place()
    }

    private fun place() {
        val address = wanted ?: return
        if (!on || up == address || taken(address)) return
        placed += address
        radio.connect(address)
    }

    private fun drop(address: String) {
        placed -= address
        if (up == address) up = null
        if (!taken(address)) radio.cancel(address)
    }

    private companion object {
        const val FAILURES_IN_REACH = 3
    }
}
