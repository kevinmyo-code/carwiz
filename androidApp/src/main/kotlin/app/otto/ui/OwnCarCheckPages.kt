package app.otto.ui

import app.otto.cartools.CodeFactsPage
import app.otto.cartools.RecallsPage
import app.otto.cartools.TestResultsPage
import app.otto.graph.OwnCarChecks
import app.otto.model.CarId
import app.otto.obd.DtcCode
import kotlinx.coroutines.CoroutineScope

class OwnCarCheckPages(private val checks: OwnCarChecks) {
    fun codeFacts(car: CarId, code: DtcCode, screen: CoroutineScope): CodeFactsPage = checks.codeFacts(car, code.value, screen)

    fun testResults(car: CarId, screen: CoroutineScope): TestResultsPage = checks.testResults(car, screen)

    fun recalls(car: CarId, screen: CoroutineScope): RecallsPage = checks.recalls(car, screen)
}
