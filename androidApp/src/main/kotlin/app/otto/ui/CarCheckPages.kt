package app.otto.ui

import app.otto.cartools.CodeFactsPage
import app.otto.cartools.RecallsPage
import app.otto.cartools.TestResultsPage
import app.otto.graph.CarChecks
import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.voice.VehicleKnowledge
import kotlinx.coroutines.CoroutineScope

class CarCheckPages(private val checks: CarChecks, private val knowledge: VehicleKnowledge) {
    fun codeFacts(car: CarId, code: DtcCode, screen: CoroutineScope): CodeFactsPage = checks.codeFacts(car, code.value, screen)

    fun testResults(car: CarId, screen: CoroutineScope): TestResultsPage = checks.testResults(car, screen)

    fun recalls(car: CarId, screen: CoroutineScope): RecallsPage = checks.recalls(car, knowledge, screen)
}
