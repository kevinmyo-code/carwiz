package app.otto.ios

class SharedFiles internal constructor() {
    private val logbooks = PhoneFolder.toShare("logbooks")
    private val logs = PhoneFolder.toShare("logs")

    @Throws(IllegalStateException::class)
    fun logbook(name: String): String {
        logbooks.ready()
        return logbooks.file(name)
    }

    internal suspend fun debugLog(log: IphoneDebugLog): String {
        logs.ready()
        return logs.file("otto-debug.log").also { log.exportTo(it) }
    }

    internal fun eraseLogbooks() = removeIfThere(logbooks.path)

    internal fun eraseDebugLog() = removeIfThere(logs.path)
}
