package app.otto.backend

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.security.GeneralSecurityException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PrefsTokenStoreTest {
    private val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("install-test", Context.MODE_PRIVATE)

    private object Reversed : TokenCipher {
        override fun seal(plain: ByteArray) = plain.reversedArray()

        override fun open(sealed: ByteArray) = sealed.reversedArray()
    }

    private object KeyGone : TokenCipher {
        override fun seal(plain: ByteArray) = plain

        override fun open(sealed: ByteArray): ByteArray = throw GeneralSecurityException("key permanently invalidated")
    }

    @Test
    fun aSavedTokenReadsBackAndIsStoredSealed() {
        PrefsTokenStore(prefs, Reversed).write("secret-token")
        assertEquals("secret-token", PrefsTokenStore(prefs, Reversed).read())
        assertFalse(prefs.all.values.any { "secret-token" in it.toString() })
    }

    @Test
    fun aTokenWhoseKeyIsGoneReadsAsNoTokenSoTheAppRegistersAgain() {
        PrefsTokenStore(prefs, KeyGone).write("secret-token")
        assertNull(PrefsTokenStore(prefs, KeyGone).read())
        assertNull(PrefsTokenStore(prefs, Reversed).read())
    }

    @Test
    fun aGarbledTokenReadsAsNoTokenSoTheAppRegistersAgain() {
        prefs.edit().putString("install_token", "not base64 !").commit()
        assertNull(PrefsTokenStore(prefs, Reversed).read())
        assertNull(prefs.getString("install_token", null))
    }

    @Test
    fun noTokenReadsAsNull() {
        PrefsTokenStore(prefs, Reversed).clear()
        assertNull(PrefsTokenStore(prefs, Reversed).read())
    }
}
