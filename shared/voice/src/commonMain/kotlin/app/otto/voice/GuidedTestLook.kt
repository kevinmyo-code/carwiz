package app.otto.voice

data class GuidedTestLook(val name: String, val steps: List<StepLook>, val result: List<String>) {
    companion object {
        fun of(test: GuidedTest): GuidedTestLook = GuidedTestLook(
            test.name.replaceFirstChar { it.titlecase() },
            test.steps.map { step -> StepLook(StepPictogram.of(step), title(step), detail(step), done(step, test.outcome)) },
            result(test.outcome),
        )

        private fun done(step: TestStep, run: TestRun): Boolean = when (run) {
            is TestRun.CannotRun, is TestRun.NotWarm -> false
            is TestRun.StepsLeft -> step !in run.steps
            is TestRun.Verdict -> true
        }

        private fun title(step: TestStep): String = when (step) {
            is TestStep.WarmUp -> "Warm up"
            is TestStep.DriveFirst -> "Drive first"
            is TestStep.Idle -> "Idle, parked"
            is TestStep.ParkedRev -> "Hold the revs, parked"
            is TestStep.Steady -> "Hold steady"
            is TestStep.Cruise -> "Cruise"
        }

        private fun detail(step: TestStep): String = when (step) {
            is TestStep.WarmUp -> "Coolant at least ${step.coolant.said}"
            is TestStep.DriveFirst -> "At least ${step.minutes} min"
            is TestStep.Idle -> "Below ${step.belowRpm} rpm for ${step.seconds} s"
            is TestStep.ParkedRev -> "${step.fromRpm} to ${step.toRpm} rpm for ${step.seconds} s"
            is TestStep.Steady -> "A steady drive, or ${step.fromRpm} to ${step.toRpm} rpm parked for ${step.seconds} s"
            is TestStep.Cruise -> "At least ${step.atLeast.said} for ${step.seconds} s"
        }

        private fun result(run: TestRun): List<String> = when (run) {
            is TestRun.CannotRun -> listOf("The test cannot run: ${run.reason}.")
            is TestRun.NotWarm -> listOf("The coolant reads ${run.coolant.said}. The test needs ${run.warmAt.said}.")
            is TestRun.StepsLeft -> listOf("Tell Otto when the steps are done.")
            is TestRun.Verdict -> run.banks.map { "${it.where}: ${it.said}" }
        }
    }
}

data class StepLook(val sketch: Sketch, val title: String, val detail: String, val done: Boolean)
