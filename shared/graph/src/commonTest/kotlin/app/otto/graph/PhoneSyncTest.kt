package app.otto.graph

import app.otto.backend.AccountLink
import app.otto.backend.AccountState
import app.otto.backend.AccountStore
import app.otto.backend.InstallToken
import app.otto.backend.ProviderToken
import app.otto.backend.SignInEnd
import app.otto.backend.SignInProvider
import app.otto.backend.TokenStore
import app.otto.cartools.GarageNameBook
import app.otto.garage.Garage
import app.otto.garage.LogBatch
import app.otto.garage.LogDelete
import app.otto.garage.LogSent
import app.otto.garage.LogUploads
import app.otto.garage.OutcomeUploads
import app.otto.garage.RecordedDrive
import app.otto.garage.logService
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.UserName
import app.otto.model.Vin
import app.otto.sync.SyncState
import app.otto.voice.CallDistiller
import app.otto.voice.Distilled
import app.otto.voice.FeedbackBox
import app.otto.voice.MemoryShelf
import app.otto.voice.PastCall
import app.otto.voice.PastCallCar
import app.otto.voice.PastLine
import app.otto.voice.ServerAnswer
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptUploads
import app.otto.voice.VoiceLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneSyncTest {
    private val cloud = Cloud()
    private var calls = 0

    private inner class Phone(private val test: TestScope, remembers: Boolean = true) {
        val appShown = MutableStateFlow(true)
        val photosRemoved = mutableListOf<CarId>()
        private val install = cloud.Install()
        private var identity = SAM
        private val distiller = CallDistiller { call, _, _ -> Distilled.Changes(note = (call.lines.first() as PastLine.Said).text, changes = emptyList()) }
        private val graph = test.phoneGraph(if (remembers) MemoryFiles(MemoryText(), NoCopies(), distiller) else null, noUploads, appShown)
        val account = AccountLink(
            install,
            { _, _ -> ProviderToken.Issued(identity) },
            SavedAccount(),
            GarageNameBook(graph.garage),
            InstallToken(SavedToken(), test.backgroundScope) { "install" },
            VoiceLog {},
        )
        val sync = graph.phoneSync(build = 1, account, SyncPorts(install, OpenCipher, photosRemoved::add))
        val drives = graph.drives

        init {
            graph.start()
            test.backgroundScope.launch { sync.run() }
        }

        suspend fun signIn(identity: String = SAM) {
            this.identity = identity
            assertEquals(SignInEnd.SignedIn, account.signIn(SignInProvider.Google))
            test.aWhilePasses()
        }

        suspend fun garage(): Garage = graph.garage.load()

        suspend fun change(edit: (Garage) -> Garage) = graph.garage.update(edit)

        suspend fun callsAbout(car: CarId, said: String) {
            val call = PastCall(
                started = now - (++calls).hours,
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

        fun opensTheApp() {
            appShown.value = false
            test.runCurrent()
            appShown.value = true
            test.runCurrent()
        }
    }

    @Test
    fun theNextPhoneGetsTheCarsTheLogbookTheNotesAndTheName() = runTest {
        val old = Phone(this)
        old.change { it.add(gti, "GTI").logService(gti, oilChange).name(UserName.Known("Sam")) }
        old.callsAbout(gti, "It shakes above sixty")
        old.signIn()

        val new = Phone(this)
        new.signIn()

        assertEquals(listOf("GTI"), new.garage().cars.map { it.name })
        assertEquals(listOf(oilChange), new.garage().cars.single().maintenance.entries)
        assertEquals(setOf<Pair<CarId?, String>>(gti to "It shakes above sixty"), new.notes())
        assertEquals(UserName.Known("Sam"), new.garage().userName)
        assertEquals(SyncState.InStep, new.sync.state.value)
    }

    @Test
    fun aNoteAboutACarThatBothPhonesHadIsAboutEachPhonesOwnCar() = runTest {
        val old = Phone(this)
        old.change { it.add(gti, "GTI", vin) }
        old.callsAbout(gti, "It shakes above sixty")
        old.signIn()

        val sameGti = CarId("gti-on-the-next-phone")
        val new = Phone(this)
        new.change { it.add(sameGti, "GTI", vin) }
        new.callsAbout(sameGti, "The belt was done in May")
        new.signIn()
        aWhilePasses()

        assertEquals(listOf(sameGti), new.garage().cars.map { it.id })
        assertEquals(setOf<Pair<CarId?, String>>(sameGti to "It shakes above sixty", sameGti to "The belt was done in May"), new.notes())
        assertEquals(setOf<Pair<CarId?, String>>(gti to "It shakes above sixty", gti to "The belt was done in May"), old.notes())
    }

    @Test
    fun aCarDeletedOnOnePhoneLeavesTheOtherWithAllThatWasKeptOfIt() = runTest {
        val here = Phone(this)
        here.change { it.add(gti, "GTI").add(e36, "E36") }
        here.signIn()
        val there = Phone(this)
        there.signIn()
        there.callsAbout(gti, "It shakes above sixty")
        there.callsAbout(e36, "It slips in third gear")
        there.drives.save(driveIn(gti))
        there.drives.save(driveIn(e36))
        aWhilePasses()

        here.change { it.delete(gti) }
        aWhilePasses()

        assertEquals(listOf(e36), there.garage().cars.map { it.id })
        assertEquals(setOf<Pair<CarId?, String>>(e36 to "It slips in third gear"), there.notes())
        assertEquals(emptyList(), there.drives.startTimes(gti))
        assertEquals(1, there.drives.startTimes(e36).size)
        assertEquals(listOf(gti), there.photosRemoved)
    }

    @Test
    fun aNameThatOttoLearnsReachesTheOtherPhoneWhenItsAppIsOpened() = runTest {
        val here = Phone(this)
        here.signIn()
        val there = Phone(this)
        there.signIn()

        here.change { it.name(UserName.Known("Sam")) }
        aWhilePasses()
        there.opensTheApp()

        assertEquals(UserName.Known("Sam"), there.garage().userName)
    }

    @Test
    fun signingOutKeepsTheCarsHereAndStopsSync() = runTest {
        val here = Phone(this)
        here.change { it.add(gti, "GTI") }
        here.signIn()
        val there = Phone(this)
        there.signIn()

        there.account.signOut()
        here.change { it.add(e36, "E36") }
        aWhilePasses()

        assertEquals(listOf(gti), there.garage().cars.map { it.id })
        assertEquals(SyncState.Off, there.sync.state.value)
    }

    @Test
    fun anotherAccountGetsNothingOfThisPhoneUntilTheUserAddsIt() = runTest {
        val phone = Phone(this)
        phone.change { it.add(gti, "GTI") }
        phone.signIn(SAM)
        phone.account.signOut()

        phone.signIn(ALEX)
        assertEquals(SyncState.AnotherAccount, phone.sync.state.value)
        assertEquals(0, cloud.held(ALEX))

        phone.sync.addToThisAccount()
        aWhilePasses()
        assertEquals(SyncState.InStep, phone.sync.state.value)
        assertTrue(cloud.held(ALEX) > 0)
    }

    @Test
    fun aDeletedAccountLeavesTheCarsHereForTheNextAccount() = runTest {
        val phone = Phone(this)
        phone.change { it.add(gti, "GTI") }
        phone.signIn(SAM)

        assertTrue(phone.sync.deleteAccount())
        aWhilePasses()
        assertEquals(AccountState.SignedOut, phone.account.state.value)
        assertEquals(listOf(gti), phone.garage().cars.map { it.id })

        phone.signIn(ALEX)
        assertEquals(SyncState.InStep, phone.sync.state.value)
        assertTrue(cloud.held(ALEX) > 0)
    }

    @Test
    fun aPhoneThatRemembersNothingSyncsItsCars() = runTest {
        val old = Phone(this, remembers = false)
        old.change { it.add(gti, "GTI") }
        old.signIn()

        val new = Phone(this, remembers = false)
        new.signIn()

        assertEquals(listOf(gti), new.garage().cars.map { it.id })
    }

    private companion object {
        const val SAM = "sam"
        const val ALEX = "alex"
        val gti = CarId("gti")
        val e36 = CarId("e36")
        val vin = checkNotNull(Vin.parse("WVWZZZ1KZAW000001"))
        val now = Instant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())
        val oilChange = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 21)), Miles(61_500), EntrySource.App)

        fun driveIn(car: CarId) = RecordedDrive(car, now, now + 20.minutes, emptyMap(), emptyList())

        fun TestScope.aWhilePasses() = advanceTimeBy(6.minutes)
    }
}

private val noUploads = BackendPorts(
    reachable = false,
    object : TranscriptUploads {
        override suspend fun upload(call: PastCall): ServerAnswer = error("no call is uploaded in these tests")

        override suspend fun delete(started: Instant): ServerAnswer = ServerAnswer.Done

        override suspend fun deleteAll(): ServerAnswer = ServerAnswer.Done
    },
    OutcomeUploads { _ -> error("no outcome is due in these tests") },
    object : LogUploads {
        override suspend fun upload(batch: LogBatch): LogSent = error("no log is uploaded in these tests")

        override suspend fun deleteAll(): LogDelete = LogDelete.Done
    },
    FeedbackBox { error("no report is sent in these tests") },
)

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
