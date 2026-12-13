package app.otto.backend

fun interface Registration {
    fun register(): String
}

class InstallToken(private val store: TokenStore, private val registration: Registration) {
    @Synchronized
    fun value(): String = store.read() ?: registration.register().also(store::write)

    @Synchronized
    fun stored(): String? = store.read()

    @Synchronized
    fun forget() = store.clear()
}
