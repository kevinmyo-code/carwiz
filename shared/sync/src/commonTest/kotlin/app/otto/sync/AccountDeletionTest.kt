package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AccountDeletionTest : SyncBench() {
    private fun owners() = listOf(garage, memory).map { it.marks }

    private fun TestScope.inStepWithACar() {
        garage.edit(car, text("Civic"))
        starts()
        assertEquals(SyncState.InStep, sync.state.value)
    }

    private fun deletes(): Boolean {
        signedIn.value = false
        return true
    }

    @Test
    fun theMarksNameNoAccountOnceItIsDeleted() = runTest {
        inStepWithACar()
        assertTrue(sync.deleteAccount(::deletes))
        assertEquals(listOf<SyncMarks?>(SyncMarks.OwnerUnknown, SyncMarks.OwnerUnknown), owners())
        passes(6.minutes)
        assertEquals(listOf<SyncMarks?>(SyncMarks.OwnerUnknown, SyncMarks.OwnerUnknown), owners())
    }

    @Test
    fun aDeletionThatFailsKeepsTheMarksAndSyncGoesOn() = runTest {
        inStepWithACar()
        val before = owners()
        val held = live()
        assertFalse(sync.deleteAccount { false })
        assertEquals(before, owners())

        garage.edit(partKey("car", "2"), text("Track car"))
        passes(1.minutes)

        assertEquals(SyncState.InStep, sync.state.value)
        assertEquals(held + 1, live())
    }

    @Test
    fun noRoundRunsWhileTheAccountIsBeingDeleted() = runTest {
        inStepWithACar()
        var asked = 0
        assertTrue(
            sync.deleteAccount {
                garage.edit(car, text("Track car"))
                asked = requestsAfter(6.minutes)
                deletes()
            },
        )
        assertEquals(0, asked)
    }

    @Test
    fun aPhoneThatNeverSyncedHasNoMarksAfterwards() = runTest {
        garage.edit(car, text("Civic"))
        server.beforeAnswer = { offline }
        starts()
        assertTrue(sync.deleteAccount(::deletes))
        runCurrent()
        assertEquals(listOf<SyncMarks?>(null, null), owners())
    }

    @Test
    fun theMarksNameNoAccountEvenWhenTheKeyCouldNotBeAskedFor() = runTest {
        AccountRound(listOf(garage, memory), server, FakeCipher(), "build-1") {}.run()
        server.beforeAnswer = { offline }
        starts()
        assertTrue(sync.deleteAccount(::deletes))
        assertEquals(listOf<SyncMarks?>(SyncMarks.OwnerUnknown, SyncMarks.OwnerUnknown), owners())
    }
}
