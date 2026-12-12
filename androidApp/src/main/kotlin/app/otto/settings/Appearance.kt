package app.otto.settings

enum class Appearance(val key: String) {
    FollowSystem("system"),
    Dark("dark"),
    Light("light"),
    ;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        FollowSystem -> systemDark
        Dark -> true
        Light -> false
    }

    companion object {
        fun ofKey(key: String): Appearance? = entries.firstOrNull { it.key == key }
    }
}
