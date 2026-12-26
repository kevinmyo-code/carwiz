package app.otto.graph

import app.otto.backend.AccountLink
import app.otto.backend.AccountStore
import app.otto.backend.InstallToken
import app.otto.backend.NoPushServer
import app.otto.backend.ProviderToken
import app.otto.backend.SignInEnd
import app.otto.backend.SignInProvider
import app.otto.backend.TokenStore
import app.otto.cartools.GarageNameBook
import app.otto.garage.FilingTarget
import app.otto.garage.Garage
import app.otto.garage.OutcomeCopy
import app.otto.garage.OutcomeUploads
import app.otto.garage.Received
import app.otto.garage.RecordedDrive
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.garage.deleteService
import app.otto.garage.editService
import app.otto.garage.logService
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.obd.CarOdometer
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Readiness
import app.otto.obd.Reading
import app.otto.voice.CallDistiller
import app.otto.voice.Distilled
import app.otto.voice.Forgetting
import app.otto.voice.Forgotten
import app.otto.voice.KnowledgeLookup
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryKind
import app.otto.voice.MemoryShelf
import app.otto.voice.MemoryStore
import app.otto.voice.PastCall
import app.otto.voice.PastCallCar
import app.otto.voice.PastLine
import app.otto.voice.ProfileAnswer
import app.otto.voice.Remembered
import app.otto.voice.TranscriptLine
import app.otto.voice.VoiceLog
import app.otto.voice.demo.NoReportServer
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
internal class SyncedPhone(private val test: TestScope, cloud: Cloud, remembers: Boolean = true) {
    val appShown = MutableStateFlow(true)
    val photosRemoved = mutableListOf<CarId>()
    val install = cloud.Install()
    var readsCalls = true
    private var identity = SAM
    private var calls = 0
    private val taught = mutableMapOf<Instant, Lesson>()
    private val distiller = CallDistiller { call, known, _, _ ->
        val lesson = taught[call.started] ?: Lesson()
        if (readsCalls) Distilled.Changes((call.lines.first() as PastLine.Said).text, lesson.changes(known), profile = lesson.profile) else Distilled.Retry("offline")
    }
    private val memory = MemoryFiles(Memory(), Unreadable(), distiller).takeIf { remembers }
    private val graph = test.phoneGraph(
        PhoneFiles(Text(), {}, Text(), Drives(), Calls(), Unreadable(), memory, Text(), Text()),
        BackendPorts(reachable = false, CountedUploads(), OutcomeUploads { _ -> error("no outcome is due in these tests") }, CountedLogs(), NoReportServer, NoPushServer, { KnowledgeLookup.NotMatched }),
        appShown = appShown,
        removeCarPhoto = photosRemoved::add,
    )
    private val token = InstallToken(SavedToken(), test.backgroundScope) { "install" }
    val account = AccountLink(
        install,
        { _, _ -> ProviderToken.Issued(identity) },
        SavedAccount(),
        GarageNameBook(graph.garage),
        token,
        VoiceLog {},
    )
    val sync = graph.phoneSync(build = 1, account, SyncPorts(install, OpenCipher))
    val drives = graph.drives

    init {
        graph.start()
        test.backgroundScope.launch { sync.run() }
    }

    suspend fun signIn(identity: String = SAM) {
        signInOnly(identity)
        test.aWhilePasses()
    }

    suspend fun signInOnly(identity: String) {
        this.identity = identity
        assertEquals(SignInEnd.SignedIn, account.signIn(SignInProvider.Google))
    }

    suspend fun signOut() {
        assertTrue(sync.signOut())
        test.runCurrent()
    }

    suspend fun deletesItsData(): DeletionEnd = graph.dataDeletion(token, {}, sync, OwnFiles(emptyList()) {}, Dispatchers.Unconfined).delete()

    suspend fun registers() = token.value()

    suspend fun garage(): Garage = graph.garage.load()

    suspend fun cars(): List<CarId> = garage().cars.map { it.id }

    suspend fun change(edit: (Garage) -> Garage) = graph.garage.update(edit)

    suspend fun callsAbout(car: CarId, said: String) = hangsUp(now - (++calls).hours - install.number.minutes, PastCallCar.Own(car), said)

    suspend fun calls(started: Instant, car: CarId? = null, profile: List<ProfileAnswer> = emptyList(), teaches: (List<Remembered>) -> List<MemoryChange> = { emptyList() }) {
        taught[started] = Lesson(profile, teaches)
        hangsUp(started, car?.let(PastCallCar::Own) ?: PastCallCar.NoCar, "I told you a whole sentence about it.")
    }

    suspend fun learns(text: String, daysAgo: Int) = calls(now - daysAgo.days) { listOf(MemoryChange.Learn(MemoryKind.AboutUser, text)) }

    private suspend fun hangsUp(started: Instant, car: PastCallCar, said: String) {
        val call = PastCall(started, car = null, length = 1.minutes, lines = listOf(PastLine.Said(TranscriptLine.Who.User, said, 1.seconds)), garageCar = car)
        graph.callHistory.keep(call)
        graph.callMemory.kept(call)
        test.runCurrent()
    }

    suspend fun deletesCall(started: Instant) {
        assertTrue(graph.callHistory.delete(started))
        assertTrue(graph.callMemory.deleted(started))
        test.runCurrent()
    }

    suspend fun deletesAllCalls() {
        assertTrue(graph.callHistory.deleteAll())
        assertTrue(graph.callMemory.deletedAll())
        test.runCurrent()
    }

    suspend fun memory(): MemoryStore = graph.callMemory.shelf.filterIsInstance<MemoryShelf.Kept>().first().store

    suspend fun facts(): List<String> = memory().memories.map { it.text }.sorted()

    suspend fun notes(): Set<Pair<CarId?, String>> = memory().notes.map { it.car to it.text }.toSet()

    suspend fun forgets(item: MemoryItem): Forgotten = assertIs<Forgetting.Forgot>(graph.callMemory.forget(item)).undo.also { test.runCurrent() }

    suspend fun undoes(forgotten: Forgotten) {
        assertTrue(graph.callMemory.restore(forgotten))
        test.runCurrent()
    }

    suspend fun forgetsEverythingItRemembers() = graph.callMemory.forgetEverything()

    fun opensTheApp() {
        putsTheAppAway()
        appShown.value = true
        test.runCurrent()
    }

    fun putsTheAppAway() {
        appShown.value = false
        test.runCurrent()
    }
}

private class Lesson(val profile: List<ProfileAnswer> = emptyList(), val changes: (List<Remembered>) -> List<MemoryChange> = { emptyList() })

internal const val SAM = "sam"
internal const val ALEX = "alex"
internal const val KIM = "kim"
internal val gti = CarId("gti")
internal val e36 = CarId("e36")
internal val now = Instant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())
internal val oilChange = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 21)), Miles(61_500), EntrySource.App)

internal fun Garage.logService(id: CarId, entry: ServiceEntry): Garage = logService(id, entry, now, TimeZone.UTC)

internal fun Garage.editService(id: CarId, was: ServiceEntry, entry: ServiceEntry): Garage = editService(id, was, entry, now, TimeZone.UTC)

internal fun Garage.deleteService(id: CarId, was: ServiceEntry): Garage = deleteService(id, was, now, TimeZone.UTC)

internal fun Garage.scanned(id: CarId, at: Instant, found: List<DtcCode>, monitors: Map<Monitor, MonitorState> = emptyMap()): Garage {
    val readiness = Reading.Read(Readiness(found.isNotEmpty(), found.size, monitors))
    val scan = CarScan(Reading.NotRead.NoData, Reading.Read(found), Reading.Read(emptyList()), Reading.Read(emptyList()), readiness, Reading.Read(CarOdometer.NotSupported))
    return (receive(Scan(at, scan), FilingTarget.UserPicked(id)) as Received.Saved).garage
}

internal fun SavedCar.withoutOwnMarks(): SavedCar = copy(decode = null, diagnoses = diagnoses.map { it.copy(upload = OutcomeCopy.KeptOnPhone) })

internal fun driveIn(car: CarId) = RecordedDrive(car, now, now + 20.minutes, emptyMap(), emptyList())

@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.aWhilePasses() = advanceTimeBy(6.minutes)

internal fun TestScope.meet(vararg phones: SyncedPhone) = meet(phones.asList())

internal fun TestScope.meet(phones: List<SyncedPhone>) = repeat(3) {
    phones.forEach { it.opensTheApp() }
    aWhilePasses()
}

internal class SavedAccount : AccountStore {
    private var saved: String? = null

    override fun read(): String? = saved

    override fun write(account: String) {
        saved = account
    }

    override fun clear() {
        saved = null
    }
}

internal class SavedToken : TokenStore {
    private var saved: String? = null

    override fun read(): String? = saved

    override fun write(token: String) {
        saved = token
    }

    override fun clear() {
        saved = null
    }
}
