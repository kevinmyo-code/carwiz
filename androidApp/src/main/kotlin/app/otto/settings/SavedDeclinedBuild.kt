package app.otto.settings

import android.content.SharedPreferences
import app.otto.graph.DeclinedBuild

class SavedDeclinedBuild(private val prefs: SharedPreferences) : DeclinedBuild {
    override fun read(): Int? = if (prefs.contains(KEY)) prefs.getInt(KEY, 0) else null

    override fun keep(build: Int) = prefs.edit().putInt(KEY, build).apply()

    private companion object {
        const val KEY = "declined_build"
    }
}
