package app.otto.obd

enum class SinceClearedAsk { Skip, Read }

data class ScanAsks(val frame: FrameWanted = FrameWanted.Always, val sinceCleared: SinceClearedAsk = SinceClearedAsk.Skip)
