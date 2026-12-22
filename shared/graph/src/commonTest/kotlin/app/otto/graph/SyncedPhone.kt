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
import app.otto.garage.Garage
import app.otto.garage.OutcomeUploads
import app.otto.garage.RecordedDrive
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.voice.CallDistiller
import app.otto.voice.Distilled
import app.otto.voice.MemoryShelf
import app.otto.voice.PastCall
import app.otto.voice.PastCallCar
import app.otto.voice.PastLine
import app.otto.voice.TranscriptLine
import app.otto.voice.VoiceLog
import app.otto.voice.demo.NoFeedbackBox
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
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

@OptIn(ExperimentalCoroutinesApi::class)
internal class SyncedPhone(private val test: TestScope, cloud: Cloud, remembers: Boolean = true) {
    val appShown = MutableStateFlow(true)
    val photosRemoved = mutableListOf<CarId>()
    val install = cloud.Install()
    private var identity = SAM
    private var calls = 0
    private val distiller = CallDistiller { call, _, _ -> Distilled.Changes(note = (call.lines.first() as PastLine.Said).text, changes = emptyList()) }
    private val memory = MemoryFiles(Memory(), Unreadable(), distiller).takeIf { remembers }
    private val graph = test.phoneGraph(
        PhoneFiles(Text(), {}, Text(), Drives(), Calls(), Unreadable(), memory, Text()),
        BackendPorts(reachable = false, CountedUploads(), OutcomeUploads { _ -> error("no outcome is due in these tests") }, CountedLogs(), NoFeedbackBox, NoPushServer),
        appShown = appShown,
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
    val sync = graph.phoneSync(build = 1, account, SyncPorts(install, OpenCipher, photosRemoved::add))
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

    suspend fun garage(): Garage = graph.garage.load()

    suspend fun cars(): List<CarId> = garage().cars.map { it.id }

    suspend fun change(edit: (Garage) -> Garage) = graph.garage.update(edit)

    suspend fun callsAbout(car: CarId, said: String) {
        val call = PastCall(
            started = now - (++calls).hours - install.number.minutes,
            car = null,
            length = 1.minutes,
            lines = listOf(PastLine.Said(TranscriptLine.Who.User, said, 1.seconds)),
            garageCar = PastCallCar.Own(car),
        )
        graph.callHistory.keep(call)
        graph.callMemory.kept(call)
        test.runCurrent()
    }

    suspend fun notes(): Set<Pair<CarId?, String>> = graph.callMemory.shelf.filterIsInstance<MemoryShelf.Kept>().first().store.notes.map { it.car to it.text }.toSet()

    suspend fun forgetsEverythingItRemembers() = graph.callMemory.forgetEverything()

    fun opensTheApp() {
        appShown.value = false
        test.runCurrent()
        appShown.value = true
        test.runCurrent()
    }
}

internal const val SAM = "sam"
internal const val ALEX = "alex"
internal const val KIM = "kim"
internal val gti = CarId("gti")
internal val e36 = CarId("e36")
internal val now = Instant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())
internal val oilChange = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 21)), Miles(61_500), EntrySource.App)

internal fun driveIn(car: CarId) = RecordedDrive(car, now, now + 20.minutes, emptyMap(), emptyList())

@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.aWhilePasses() = advanceTimeBy(6.minutes)

private class SavedAccount : AccountStore {
    private var saved: String? = null

    override fun read(): String? = saved

    override fun write(account: String) {
        saved = account
    }

    override fun clear() {
        saved = null
    }
}

private class SavedToken : TokenStore {
    private var saved: String? = null

    override fun read(): String? = saved

    override fun write(token: String) {
        saved = token
    }

    override fun clear() {
        saved = null
    }
}
