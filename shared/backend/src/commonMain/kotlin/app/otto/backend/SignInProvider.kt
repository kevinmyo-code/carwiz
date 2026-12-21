package app.otto.backend

enum class SignInProvider(val wire: String) {
    Google("google"),
    Apple("apple"),
    ;

    companion object {
        fun fromWire(wire: String): SignInProvider? = entries.firstOrNull { it.wire == wire }
    }
}
