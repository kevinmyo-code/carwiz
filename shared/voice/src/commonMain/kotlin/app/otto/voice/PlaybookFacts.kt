package app.otto.voice

import app.otto.model.rounded

data class PlaybookFacts(
    val code: String,
    val meaning: String?,
    val alsoCovers: List<String>,
    val causes: List<String>,
    val fix: String,
    val costLowUsd: Int,
    val costHighUsd: Int,
    val test: GuidedTest?,
    val bulletins: List<CarBulletin> = emptyList(),
    val ownerReports: List<CarBulletin> = emptyList(),
    val leaks: LeakMap? = null,
    val misfire: MisfireMap? = null,
)

data class CarBulletin(val finding: String, val source: String)

data class GuidedTest(val name: String, val steps: List<TestStep>, val outcome: TestRun)

data class Amount(val value: Double, val unit: String, val decimals: Int, val signed: Boolean = false) {
    val said: String get() = listOf(value.rounded(decimals, signed), unit).filter { it.isNotEmpty() }.joinToString(" ")
}

data class NamedAmount(val name: String, val amount: Amount)

sealed interface TestStep {
    data class WarmUp(val coolant: Amount) : TestStep

    data class DriveFirst(val minutes: Int) : TestStep

    data class Idle(val belowRpm: Int, val seconds: Int) : TestStep

    data class ParkedRev(val fromRpm: Int, val toRpm: Int, val seconds: Int) : TestStep

    data class Steady(val fromRpm: Int, val toRpm: Int, val seconds: Int) : TestStep

    data class Cruise(val atLeast: Amount, val seconds: Int) : TestStep
}

sealed interface TestRun {
    data class CannotRun(val reason: String) : TestRun

    data class NotWarm(val coolant: Amount, val warmAt: Amount) : TestRun

    data class StepsLeft(val steps: List<TestStep>) : TestRun

    data class Verdict(val banks: List<BankVerdict>) : TestRun
}

data class BankVerdict(val bank: Int?, val said: String, val measured: List<NamedAmount>) {
    val where: String get() = bank?.let { "Bank $it" } ?: "Whole engine"
}
