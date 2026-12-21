package app.otto.backend

import android.content.SharedPreferences

class PrefsAccountStore(private val prefs: SharedPreferences) : AccountStore {
    override fun read(): String? = prefs.getString(ACCOUNT, null)

    override fun write(account: String) = save(prefs.edit().putString(ACCOUNT, account))

    override fun clear() = save(prefs.edit().remove(ACCOUNT))

    private fun save(edit: SharedPreferences.Editor) = check(edit.commit()) { "the account could not be saved" }

    companion object {
        const val PREFS = "account"
        private const val ACCOUNT = "account"
    }
}
