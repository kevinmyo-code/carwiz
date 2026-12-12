package app.otto.backend

import kotlin.test.Test
import kotlin.test.assertEquals

class InstallTokenTest {
    private var registered = 0
    private val store = MemoryTokenStore()
    private val token = InstallToken(store) { "token-${++registered}" }

    @Test
    fun theFirstAskRegistersAndLaterAsksReuseTheSavedToken() {
        assertEquals("token-1", token.value())
        assertEquals("token-1", token.value())
        assertEquals(1, registered)
        assertEquals("token-1", store.token)
    }

    @Test
    fun aForgottenTokenIsReplacedByANewRegistration() {
        token.value()
        token.forget()
        assertEquals("token-2", token.value())
    }
}
