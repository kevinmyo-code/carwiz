package app.otto.backend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

class InstallTokenTest {
    private var registered = 0
    private val store = MemoryTokenStore()
    private val token = InstallToken(store) { "token-${++registered}" }

    @Test
    fun theFirstAskRegistersAndLaterAsksReuseTheSavedToken() = runTest {
        assertEquals("token-1", token.value())
        assertEquals("token-1", token.value())
        assertEquals(1, registered)
        assertEquals("token-1", store.token)
    }

    @Test
    fun aForgottenTokenIsReplacedByANewRegistration() = runTest {
        token.value()
        token.forget()
        assertNull(token.stored())
        assertEquals("token-2", token.value())
    }

    @Test
    fun askingTwiceAtOnceRegistersOnce() = runTest {
        val slow = InstallToken(store) {
            yield()
            "token-${++registered}"
        }
        assertEquals(listOf("token-1", "token-1"), List(2) { async { slow.value() } }.awaitAll())
        assertEquals(1, registered)
    }
}
