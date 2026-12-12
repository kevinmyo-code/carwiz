package app.otto.backend

import android.content.SharedPreferences
import java.security.GeneralSecurityException
import java.util.Base64

class PrefsTokenStore(private val prefs: SharedPreferences, private val cipher: TokenCipher) : TokenStore {
    override fun read(): String? {
        val sealed = prefs.getString(TOKEN, null) ?: return null
        return try {
            cipher.open(Base64.getDecoder().decode(sealed)).decodeToString()
        } catch (lostKey: GeneralSecurityException) {
            unreadable()
        } catch (notBase64: IllegalArgumentException) {
            unreadable()
        }
    }

    private fun unreadable(): String? {
        clear()
        return null
    }

    override fun write(token: String) = save(prefs.edit().putString(TOKEN, Base64.getEncoder().encodeToString(cipher.seal(token.encodeToByteArray()))))

    override fun clear() = save(prefs.edit().remove(TOKEN))

    private fun save(edit: SharedPreferences.Editor) = check(edit.commit()) { "the install token could not be saved" }

    private companion object {
        const val TOKEN = "install_token"
    }
}
