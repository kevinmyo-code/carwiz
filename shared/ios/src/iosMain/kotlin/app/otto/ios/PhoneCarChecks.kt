package app.otto.ios

import app.otto.cartools.leakCheck
import app.otto.garage.SavedCar
import app.otto.garage.SavedGarage
import app.otto.graph.CarChecks
import app.otto.voice.VehicleKnowledge
import kotlinx.coroutines.CoroutineScope

class PhoneCarChecks internal constructor(
    private val garage: SavedGarage,
    private val checks: CarChecks,
    private val knowledge: VehicleKnowledge,
    private val pageScope: () -> CoroutineScope,
) {
    fun openCodeFacts(car: GarageCarView, code: String, onChange: (CodeFactsView) -> Unit): OpenCodeFacts =
        pageScope().let { OpenCodeFacts(checks.codeFacts(car.id, code, it), it, onChange) }

    fun openTestResults(car: GarageCarView, onChange: (view: TestResultsView, canReadAgain: Boolean) -> Unit): OpenTestResults =
        pageScope().let { OpenTestResults(checks.testResults(car.id, it), it, onChange) }

    fun openRecalls(car: GarageCarView, onChange: (RecallsView) -> Unit): OpenRecalls =
        pageScope().let { OpenRecalls(checks.recalls(car.id, knowledge, it), it, onChange) }

    fun leakCheck(car: GarageCarView): List<LeakFluidView> = saved(car)?.let { leakCheck(it.details) }.orEmpty().map(::leakFluidView)

    fun port(car: GarageCarView?): PortView = car?.let(::saved)?.let { portView(it.details) } ?: PortUsualSpotView

    private fun saved(car: GarageCarView): SavedCar? = garage.garage.value?.car(car.id)
}
