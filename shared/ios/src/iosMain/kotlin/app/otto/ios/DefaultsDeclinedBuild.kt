package app.otto.ios

import app.otto.graph.DeclinedBuild
import platform.Foundation.NSUserDefaults

internal class DefaultsDeclinedBuild(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) : DeclinedBuild {
    override fun read(): Int? = if (defaults.objectForKey(KEY) == null) null else defaults.integerForKey(KEY).toInt()

    override fun keep(build: Int) = defaults.setInteger(build.toLong(), forKey = KEY)

    private companion object {
        const val KEY = "declined_build"
    }
}
