package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest

class SetupRetryTest {
    private val missing = SetupResult.Stopped(SetupStop.PermissionMissing)
    private val inSettings = SetupResult.Stopped(SetupStop.PermissionInAndroidSettings)
    private val connected = SetupResult.Connected("OBDLink CX", emptyList())

    @Test
    fun theUsersNextTurnAfterAPermissionStopConnectsOnce() = runTest {
        val setup = FakeAdapterSetup(missing, connected)
        val retry = SetupRetry(setup)
        assertEquals(missing, retry.connect())
        assertEquals(connected, retry.owed(SetupTrigger.UserTurn))
        assertNull(retry.owed(SetupTrigger.UserTurn))
        assertNull(retry.owed(SetupTrigger.Allowed))
        assertEquals(2, setup.asked)
    }

    @Test
    fun allowingThePermissionAfterAStopConnectsOnceAndTheNextTurnDoesNotConnectAgain() = runTest {
        val setup = FakeAdapterSetup(inSettings, connected)
        val retry = SetupRetry(setup)
        retry.connect()
        assertEquals(connected, retry.owed(SetupTrigger.Allowed))
        assertNull(retry.owed(SetupTrigger.UserTurn))
        assertEquals(2, setup.asked)
    }

    @Test
    fun aPermissionStillMissingOnTheNextTurnStopsAgainOnceThenWaitsForTheAllow() = runTest {
        val setup = FakeAdapterSetup(missing, missing, connected)
        val retry = SetupRetry(setup)
        retry.connect()
        assertEquals(missing, retry.owed(SetupTrigger.UserTurn))
        assertNull(retry.owed(SetupTrigger.UserTurn))
        assertEquals(connected, retry.owed(SetupTrigger.Allowed))
        assertEquals(3, setup.asked)
    }

    @Test
    fun anAllowIsKeptForTheNextTurnWhenNoAppTurnRunsIt() = runTest {
        val setup = FakeAdapterSetup(missing, missing, connected)
        val retry = SetupRetry(setup)
        retry.connect()
        retry.owed(SetupTrigger.UserTurn)
        retry.allowed()
        assertEquals(connected, retry.owed(SetupTrigger.UserTurn))
        assertNull(retry.owed(SetupTrigger.Allowed))
        assertEquals(3, setup.asked)
    }

    @Test
    fun aRefusalLeavesTheNextTurnAloneAndWaitsForTheAllow() = runTest {
        val setup = FakeAdapterSetup(missing, connected)
        val retry = SetupRetry(setup)
        retry.connect()
        retry.refused()
        assertNull(retry.owed(SetupTrigger.UserTurn))
        assertEquals(connected, retry.owed(SetupTrigger.Allowed))
        assertEquals(2, setup.asked)
    }

    @Test
    fun anAllowWithNoStopOwesNothing() = runTest {
        val setup = FakeAdapterSetup(connected)
        val retry = SetupRetry(setup)
        retry.allowed()
        assertNull(retry.owed(SetupTrigger.UserTurn))
        assertEquals(0, setup.asked)
    }

    @Test
    fun anAllowsOwnPermissionStopWaitsForTheNextAllow() = runTest {
        val setup = FakeAdapterSetup(missing, missing, connected)
        val retry = SetupRetry(setup)
        retry.connect()
        retry.allowed()
        assertEquals(missing, retry.owed(SetupTrigger.Allowed))
        assertFalse(retry.due(SetupTrigger.Allowed))
        assertFalse(retry.due(SetupTrigger.UserTurn))
        retry.allowed()
        assertEquals(connected, retry.owed(SetupTrigger.Allowed))
        assertEquals(3, setup.asked)
    }

    @Test
    fun aStopForAnyOtherReasonOwesNoConnect() = runTest {
        val setup = FakeAdapterSetup(SetupResult.Stopped(SetupStop.NoAdapterFound))
        val retry = SetupRetry(setup)
        retry.connect()
        assertNull(retry.owed(SetupTrigger.UserTurn))
        assertNull(retry.owed(SetupTrigger.Allowed))
        assertEquals(1, setup.asked)
    }

    @Test
    fun aNewCallForgetsTheStop() = runTest {
        val setup = FakeAdapterSetup(missing)
        val retry = SetupRetry(setup)
        retry.connect()
        retry.newCall()
        assertNull(retry.owed(SetupTrigger.UserTurn))
        assertNull(retry.owed(SetupTrigger.Allowed))
    }

    @Test
    fun anAllowAndATurnAtTheSameTimeConnectOnlyOnce() = runTest {
        var asked = 0
        val slow = object : AdapterSetup {
            override suspend fun connect(): SetupResult {
                asked++
                delay(1_000)
                return if (asked == 1) missing else connected
            }
        }
        val retry = SetupRetry(slow)
        retry.connect()
        val allowed = async { retry.owed(SetupTrigger.Allowed) }
        val turn = async { retry.owed(SetupTrigger.UserTurn) }
        assertEquals(listOf(connected), listOfNotNull(allowed.await(), turn.await()))
        assertEquals(2, asked)
    }
}
