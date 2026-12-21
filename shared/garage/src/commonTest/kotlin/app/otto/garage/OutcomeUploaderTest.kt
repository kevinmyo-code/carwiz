package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Fuel
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.obd.DebugLog
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class OutcomeUploaderTest {
    private val civic = CarId("civic")
    private val p0171 = DtcCode.parse("P0171")!!
    private val fixedOn = Instant.parse("2027-01-10T00:00:00Z")
    private val o2Sensor = ServiceEntry(ServiceWork.Described.of("Replaced the front O2 sensor")!!, DoneWhen.On(LocalDate(2027, 1, 10)), null, EntrySource.App)
    private val ranked = listOf(RepairKind.VacuumLeak, RepairKind.FrontOxygenSensor)
    private val details = CarDetails("Honda", "Civic", 2016, null, Fuel.Gasoline)
    private val file = MemoryFile()
    private val helping = MutableStateFlow(true)
    private val server = FakeOutcomeUploads()
    private var ids = 0

    private fun fixed(): Garage {
        val garage = Garage().add(civic, "Civic")
            .diagnosed(civic, fixedOn - 3.days, setOf(p0171), ranked)
            .logService(civic, o2Sensor)
            .fixed(civic, p0171, Fix(o2Sensor, RepairKind.FrontOxygenSensor))
        return garage.copy(cars = garage.cars.map { it.copy(told = details) })
    }

    private fun Garage.scanned(daysAfterFix: Int, vararg stored: String): Garage {
        val scan = Scan(fixedOn + daysAfterFix.days, carScan(stored = codes(*stored)))
        return (receive(scan, FilingTarget.UserPicked(civic)) as Received.Saved).garage
    }

    private fun confirmed(): Garage = fixed().scanned(daysAfterFix = 16)

    private class Phone(val saved: SavedGarage, val uploader: OutcomeUploader, val running: Job)

    private suspend fun TestScope.started(garage: Garage? = null): Phone {
        val saved = SavedGarage(GarageStore(file, KeptCopies()))
        if (garage != null) saved.update { garage }
        val uploader = OutcomeUploader(saved, server, helping, DebugLog.Off, newId = { "id-${++ids}" })
        val running = backgroundScope.launch { uploader.run() }
        runCurrent()
        return Phone(saved, uploader, running)
    }

    private suspend fun TestScope.restarted(phone: Phone): Phone {
        phone.running.cancel()
        return started()
    }

    private fun Phone.copy(): OutcomeCopy = (saved.garage.value!!.car(civic)!!.diagnoses.single().state as DiagnosisState.Judged).copy

    @Test
    fun aConfirmedFixIsSentOnceWithTheCarCodesRankingFixAndDays() = runTest {
        val phone = started(confirmed())

        assertEquals(listOf(DiagnosisOutcome("id-1", details, setOf(p0171), ranked, RepairKind.FrontOxygenSensor, FixResult.Confirmed, 16)), server.sent)
        assertEquals(OutcomeCopy.Sent, phone.copy())
        restarted(phone)
        assertEquals(1, server.sent.size)
    }

    @Test
    fun aFailedFixIsSentWithTheDaysUntilTheCodeCameBack() = runTest {
        started(fixed().scanned(daysAfterFix = 2).scanned(daysAfterFix = 5, "P0171"))

        assertEquals(listOf(FixResult.Failed to 5L), server.sent.map { it.result to it.daysToResult })
    }

    @Test
    fun anOutcomeJudgedWhileTheSwitchIsOffIsNeverSent() = runTest {
        helping.value = false
        val phone = started(confirmed())

        helping.value = true
        runCurrent()

        assertEquals(emptyList(), server.sent)
        assertEquals(OutcomeCopy.Withheld, phone.copy())
    }

    @Test
    fun aFailedSendIsRetriedWithTheSameIdAndAfterARestart() = runTest {
        server.failing = true
        val phone = started(confirmed())
        advanceTimeBy(OutcomeUploader.FIRST_WAIT + 1.seconds)
        server.failing = false
        restarted(phone)

        assertEquals(listOf("id-1", "id-1", "id-1"), server.tried)
        assertEquals(listOf("id-1"), server.sent.map { it.id })
    }

    @Test
    fun aRefusedOutcomeIsNotSentAgain() = runTest {
        server.refusing = true
        val phone = started(confirmed())
        restarted(phone)

        assertEquals(listOf("id-1"), server.tried)
        assertEquals(OutcomeCopy.Withheld, phone.copy())
    }

    @Test
    fun aDueOutcomeWaitsWhileTheSwitchIsOffAndIsSentWhenItIsBackOn() = runTest {
        server.failing = true
        started(confirmed())
        helping.value = false
        server.failing = false
        advanceTimeBy(OutcomeUploader.LONGEST_WAIT)
        assertEquals(emptyList(), server.sent)

        helping.value = true
        runCurrent()

        assertEquals(listOf("id-1"), server.sent.map { it.id })
    }

    @Test
    fun withholdingUnsentOutcomesKeepsThemFromTheServer() = runTest {
        server.failing = true
        val phone = started(confirmed())

        assertEquals(true, phone.uploader.withholdUnsent())
        server.failing = false
        advanceTimeBy(OutcomeUploader.LONGEST_WAIT)

        assertEquals(emptyList(), server.sent)
        assertEquals(OutcomeCopy.Withheld, phone.copy())
    }

    @Test
    fun deletingTheFixEntryDropsItsOutcomeCopy() {
        val sent = confirmed().decideOutcomes(send = true) { "id-1" }.outcomeCopied("id-1", OutcomeCopy.Sent)
        val reopened = sent.deleteService(civic, 0, sent.car(civic)!!.maintenance.entries[0])

        assertEquals(DiagnosisState.Open, reopened.car(civic)!!.diagnoses.single().state)
        assertEquals(false, reopened.undecidedOutcomes())
    }

    @Test
    fun eachOutcomeCopyComesBackAfterARestart() = runTest {
        val due = confirmed().decideOutcomes(send = true) { "id-7" }
        val failed = fixed().scanned(daysAfterFix = 2).scanned(daysAfterFix = 5, "P0171")
        listOf(confirmed(), due, due.outcomeCopied("id-7", OutcomeCopy.Sent), failed.decideOutcomes(send = false) { "unused" }).forEach { garage ->
            GarageStore(file, KeptCopies()).save(garage)
            assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, KeptCopies()).load())
        }
    }
}

private class FakeOutcomeUploads : OutcomeUploads {
    val tried = mutableListOf<String>()
    val sent = mutableListOf<DiagnosisOutcome>()
    var failing = false
    var refusing = false

    override suspend fun upload(outcome: DiagnosisOutcome): OutcomeSent {
        tried += outcome.id
        return when {
            failing -> OutcomeSent.Failed("network")
            refusing -> OutcomeSent.Refused("http_400")
            else -> OutcomeSent.Stored.also { sent += outcome }
        }
    }
}
