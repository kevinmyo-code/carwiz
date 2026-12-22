package app.otto.settings

import android.content.SharedPreferences
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SavedTrialLock(private val prefs: SharedPreferences, private val codeSha256: String) {
    private val opened = MutableStateFlow(prefs.getBoolean(KEY, false))

    val open: StateFlow<Boolean> = opened.asStateFlow()

    fun tryCode(typed: String): Boolean {
        val code = typed.filterNot { it.isWhitespace() || it == '-' }.uppercase(Locale.ROOT)
        val sha256 = MessageDigest.getInstance("SHA-256").digest(code.toByteArray()).joinToString("") { "%02x".format(Locale.ROOT, it) }
        if (sha256 != codeSha256) return false
        prefs.edit().putBoolean(KEY, true).apply()
        opened.value = true
        return true
    }

    companion object {
        const val PREFS = "trial"
        const val CODE_SHA256 = "3443df7b11486318e04720c6c94edb20c9a1a4285c08f9e379ba4f4ae835f7d9"
        private const val KEY = "open"
    }
}
