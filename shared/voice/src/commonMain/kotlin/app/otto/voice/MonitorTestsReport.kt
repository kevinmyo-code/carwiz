package app.otto.voice

import kotlin.math.abs

internal object MonitorTestsReport {
    private const val CLOSE_TO_LIMIT = 0.1
    private const val HEDGE = "A test near or past its limit shows where to look. It does not prove that a part has failed."

    fun of(results: TestResults): String = when (results) {
        is TestResults.Unavailable -> "Monitor test results were not read: ${results.reason}."
        TestResults.OlderProtocol -> "This car uses an older OBD protocol, where monitor test results are maker-specific, so they cannot be read."
        TestResults.NoneReported -> "The car reports no monitor test results."
        is TestResults.Reported -> reported(results)
    }

    private fun reported(results: TestResults.Reported): String = buildList {
        add("Monitor test results, read just now:")
        misfireLine("Misfire count this drive cycle", results.misfires.counted { it.thisDrive })?.let(::add)
        misfireLine("Average misfire count over the last ten drive cycles", results.misfires.counted { it.lastTenAverage })?.let(::add)
        results.tests.forEach { add("- ${it.monitor}, ${it.test}: ${it.verdict()}") }
        if (results.notRead.isNotEmpty()) add("Not read: ${results.notRead.joinToString()}.")
        add(HEDGE)
    }.joinToString("\n")

    private fun List<CylinderCount>.counted(count: (CylinderCount) -> Int?): List<Pair<Int, Int>> =
        mapNotNull { cylinder -> count(cylinder)?.let { cylinder.cylinder to it } }

    private fun misfireLine(title: String, counts: List<Pair<Int, Int>>): String? {
        if (counts.isEmpty()) return null
        val misfiring = counts.filter { it.second > 0 }
        if (misfiring.isEmpty()) return "$title: 0 on each of cylinders ${counts.first().first} to ${counts.last().first}."
        val others = if (misfiring.size < counts.size) ", the others 0" else ""
        return "$title: ${misfiring.joinToString { "cylinder ${it.first} ${it.second}" }}$others."
    }

    private fun TestResult.verdict(): String {
        if (value == 0.0 && (lowest ?: 0.0) == 0.0 && (highest ?: 0.0) == 0.0) {
            return "reported all zeros, which often means it has not run since the codes were cleared"
        }
        val outcome = when {
            !passed -> "failed"
            listOfNotNull(lowest, highest).none { it != 0.0 } -> "passed"
            closeness() < CLOSE_TO_LIMIT -> "passed, close to its limit"
            else -> "passed with margin"
        }
        return "$outcome (${limits()})"
    }

    private fun TestResult.closeness(): Double =
        listOfNotNull(lowest, highest).filter { it != 0.0 }.minOf { abs(value - it) / abs(it) }

    private fun TestResult.limits(): String = buildList {
        add(if (unit == null) "raw value ${plain(value)}" else "value ${amount(value)}")
        lowest?.let { add("lower limit ${amount(it)}") }
        highest?.let { add("upper limit ${amount(it)}") }
        if (unit == null) add("unit unknown")
    }.joinToString()

    private fun TestResult.amount(number: Double): String = listOf(plain(number), unit.orEmpty()).filter { it.isNotEmpty() }.joinToString(" ")
}

internal fun plain(value: Double): String {
    val decimals = when {
        abs(value) >= 100 -> 0
        abs(value) >= 10 -> 1
        abs(value) >= 1 -> 2
        else -> 3
    }
    val rounded = value.rounded(decimals)
    return if ('.' in rounded) rounded.trimEnd('0').trimEnd('.') else rounded
}
