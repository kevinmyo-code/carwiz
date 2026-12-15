package app.otto.voice

data class PrePurchaseRead(
    val stored: List<CarCode>?,
    val permanent: List<CarCode>?,
    val kilometresSinceCleared: Measured,
    val warmUpsSinceCleared: Measured,
    val monitors: MonitorTally?,
)

data class MonitorTally(val incomplete: Int, val supported: Int)
