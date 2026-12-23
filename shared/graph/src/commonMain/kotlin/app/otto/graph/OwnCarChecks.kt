package app.otto.graph

import app.otto.cartools.CarCheckReads
import app.otto.cartools.CodeFactsPage
import app.otto.cartools.RecallsPage
import app.otto.cartools.TestResultsPage
import app.otto.garage.CarWatch
import app.otto.garage.SavedGarage
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.voice.VehicleKnowledge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

class OwnCarChecks internal constructor(private val garage: SavedGarage, watch: CarWatch, units: () -> Units, private val knowledge: VehicleKnowledge, calling: StateFlow<Boolean>) {
    private val reads = CarCheckReads(
        garage.garage,
        watch.state,
        watch::placesFor,
        watch.live,
        watch.reads.testsNow,
        settledTests = { within, fresh -> watch.reads.monitorTests(within, fresh && !calling.value) },
        watch.reads::readTestsAgain,
        watch::readFor,
        calling,
        units,
    )

    fun codeFacts(car: CarId, code: String, screen: CoroutineScope): CodeFactsPage = CodeFactsPage(car, code, screen, reads)

    fun testResults(car: CarId, screen: CoroutineScope): TestResultsPage = TestResultsPage(car, screen, reads)

    fun recalls(car: CarId, screen: CoroutineScope): RecallsPage = RecallsPage(car, screen, garage.garage, knowledge)
}
