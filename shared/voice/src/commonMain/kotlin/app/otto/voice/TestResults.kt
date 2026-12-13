package app.otto.voice

data class CylinderCount(val cylinder: Int, val thisDrive: Int?, val lastTenAverage: Int?)

data class MisfireTotal(val thisDrive: Int?, val lastTenAverage: Int?)

enum class TestOutcome { NotRunYet, PassedWithNoLimit, PassedWithMargin, PassedCloseToLimit, Failed }

data class TestResult(
    val monitor: String,
    val test: String,
    val unit: String?,
    val value: Double,
    val lowest: Double?,
    val highest: Double?,
    val outcome: TestOutcome,
)

sealed interface TestResults {
    data class Unavailable(val reason: String) : TestResults

    data object OlderProtocol : TestResults

    data object NoneReported : TestResults

    data class Reported(
        val misfires: List<CylinderCount>,
        val misfireTotal: MisfireTotal?,
        val tests: List<TestResult>,
        val notRead: List<String>,
    ) : TestResults
}
