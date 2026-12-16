package app.otto.ios

import app.otto.voice.IntroBook
import platform.Foundation.NSUserDefaults

internal class DefaultsIntroBook(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) : IntroBook {
    override suspend fun due(): Boolean = !defaults.boolForKey(KEY)

    override suspend fun introduced() = defaults.setBool(true, forKey = KEY)

    private companion object {
        const val KEY = "otto_introduced"
    }
}
