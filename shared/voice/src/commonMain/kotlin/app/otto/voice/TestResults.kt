package app.otto.voice

data class CylinderCount(val cylinder: Int, val thisDrive: Int?, val lastTenAverage: Int?)

data class TestResult(
    val monitor: String,
    val test: String,
    val unit: String?,
    val value: Double,
    val lowest: Double?,
    val highest: Double?,
    val passed: Boolean,
)

sealed interface TestResults {
    data class Unavailable(val reason: String) : TestResults

    data object OlderProtocol : TestResults

    data object NoneReported : TestResults

    data class Reported(val misfires: List<CylinderCount>, val tests: List<TestResult>, val notRead: List<String>) : TestResults
}
