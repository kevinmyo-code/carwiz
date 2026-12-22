package app.otto.graph

import app.otto.backend.ProviderToken
import app.otto.backend.SignInProvider
import app.otto.model.CarId
import app.otto.sync.AccountSync
import app.otto.sync.SyncState
import app.otto.voice.AccountCars
import app.otto.voice.CarNames
import app.otto.voice.Distilled
import app.otto.voice.MemoryBook
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryKind
import app.otto.voice.PastCall
import app.otto.voice.PastCallCar
import app.otto.voice.PastLine
import app.otto.voice.Remembered
import app.otto.voice.SyncedMemory
import app.otto.voice.TranscriptLine
import app.otto.voice.VoiceLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private object SameNames : AccountCars, CarNames {
    override suspend fun read(): CarNames = this

    override fun onAccount(car: CarId): String = car.value

    override fun onPhone(name: String) = CarId(name)
}

@OptIn(ExperimentalCoroutinesApi::class)
class DrawerPhoneMemoryTest {
    private val cloud = Cloud()
    private var today = now

    private inner class AgingPhone(private val test: TestScope) {
        private val install = cloud.Install()
        private val book = MemoryBook(Memory(), Unreadable(), { today }, VoiceLog {})
        private val shown = MutableStateFlow(false)
        private var engine = engineOf(build = "1")
        private var running: Job? = null

        private fun engineOf(build: String) = AccountSync(listOf(SyncedMemory(book, SameNames, VoiceLog {})), install, OpenCipher, build, MutableStateFlow(true), shown, MutableStateFlow(false), {}, {})

        fun updatesTheApp() {
            running?.cancel()
            engine = engineOf(build = "2")
            running = test.backgroundScope.launch { engine.run() }
        }

        suspend fun starts() = apply {
            book.load()
            install.signIn(SignInProvider.Google, ProviderToken.Issued(SAM))
            running = test.backgroundScope.launch { engine.run() }
            opensTheApp()
        }

        fun opensTheApp() {
            shown.value = true
            test.runCurrent()
            assertEquals(SyncState.InStep, engine.state.value)
            shown.value = false
            test.runCurrent()
        }

        suspend fun calls(learns: (List<Remembered>) -> List<MemoryChange>) {
            val said = listOf(PastLine.Said(TranscriptLine.Who.User, "I told you a whole sentence about it.", 1.seconds))
            val call = PastCall(today, null, 1.minutes, said, garageCar = PastCallCar.Own(gti))
            assertTrue(book.track(call))
            book.distilled(call, Distilled.Changes("a call", learns(assertNotNull(book.kept()).memories))) { true }
        }

        suspend fun remembers() = assertNotNull(book.kept()).memories.map { memory -> memory.text + ((memory as? Remembered.OpenIssue)?.let { " ${it.state}" }.orEmpty()) }
    }

    private suspend fun TestScope.keptAfterTheDrawerPhoneOpens(facts: List<MemoryChange.Learn>, mentionedEvery: Duration, times: Int, updated: Boolean = false): List<List<String>> {
        val used = AgingPhone(this).starts()
        used.calls { facts }
        used.opensTheApp()
        val drawer = AgingPhone(this).starts()
        assertEquals(used.remembers(), drawer.remembers())
        repeat(times) {
            today += mentionedEvery
            used.calls { known -> known.map { MemoryChange.Mentioned(it.id) } }
            used.opensTheApp()
        }
        today += 1.days
        if (updated) drawer.updatesTheApp()
        drawer.opensTheApp()
        used.opensTheApp()
        return listOf(used, drawer, AgingPhone(this).starts()).map { it.remembers() }
    }

    private val squeal = listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Brakes squeal when cold"))
    private val home = listOf("Lives in Denver", "Works nights", "Does brakes at home").map { MemoryChange.Learn(MemoryKind.AboutUser, it) }

    @Test
    fun anIssueThatTheUserSpokeOfYesterdayOutlivesAPhoneFromTheDrawer() = runTest {
        assertEquals(List(3) { listOf("Brakes squeal when cold Open") }, keptAfterTheDrawerPhoneOpens(squeal, 30.days, times = 4))
    }

    @Test
    fun anIssueStaysOpenWhenThePhoneFromTheDrawerThinksItClosed() = runTest {
        assertEquals(List(3) { listOf("Brakes squeal when cold Open") }, keptAfterTheDrawerPhoneOpens(squeal, 25.days, times = 4))
    }

    @Test
    fun factsThatTheUserSpokeOfYesterdayOutliveAPhoneFromTheDrawer() = runTest {
        assertEquals(List(3) { home.map { it.text } }, keptAfterTheDrawerPhoneOpens(home, 61.days, times = 6))
    }

    @Test
    fun factsOutliveAPhoneFromTheDrawerThatTookAnAppUpdateFirst() = runTest {
        assertEquals(List(3) { home.map { it.text } }, keptAfterTheDrawerPhoneOpens(home, 61.days, times = 6, updated = true))
    }

    @Test
    fun factsOutliveAPhoneFromTheDrawerThatHeardACallBeforeItSynced() = runTest {
        val used = AgingPhone(this).starts()
        used.calls { home }
        used.opensTheApp()
        val drawer = AgingPhone(this).starts()
        today += 364.days
        used.calls { known -> known.map { MemoryChange.Mentioned(it.id) } }
        used.opensTheApp()
        today += 2.days
        drawer.calls { listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Has a dog")) }
        drawer.opensTheApp()
        used.opensTheApp()
        assertEquals(List(2) { (home.map { it.text } + "Has a dog").toSet() }, listOf(used, drawer).map { it.remembers().toSet() })
    }

    @Test
    fun factsThatNobodySpokeOfForAYearGoOnBothPhones() = runTest {
        val used = AgingPhone(this).starts()
        used.calls { home }
        used.opensTheApp()
        val drawer = AgingPhone(this).starts()
        today += 366.days
        assertEquals(emptyList(), used.remembers())
        drawer.opensTheApp()
        used.opensTheApp()
        assertEquals(List(3) { emptyList() }, listOf(used, drawer, AgingPhone(this).starts()).map { it.remembers() })
    }
}
