package app.otto.ios

import app.otto.backend.AccountStore
import platform.Foundation.NSUserDefaults

internal class DefaultsAccountStore(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) : AccountStore {
    override fun read(): String? = defaults.stringForKey(KEY)

    override fun write(account: String) = defaults.setObject(account, forKey = KEY)

    override fun clear() = defaults.removeObjectForKey(KEY)

    private companion object {
        const val KEY = "account"
    }
}
