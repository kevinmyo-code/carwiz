package app.otto.ios

class SharedFiles internal constructor() {
    private val pdfs = PhoneFolder.toShare("logbooks")
    private val logs = PhoneFolder.toShare("logs")

    @Throws(IllegalStateException::class)
    fun pdf(name: String): String {
        pdfs.ready()
        return pdfs.file(name)
    }

    internal suspend fun debugLog(log: IphoneDebugLog): String {
        logs.ready()
        return logs.file("otto-debug.log").also { log.exportTo(it) }
    }

    internal fun erasePdfs() = removeIfThere(pdfs.path)

    internal fun eraseDebugLog() = removeIfThere(logs.path)
}
