package app.otto.backend

interface TokenStore {
    // CONSTRAINT: Objective-C cannot throw from a method that returns an optional, so read() carries no @Throws for the iPhone Keychain store.
    fun read(): String?

    @Throws(Exception::class)
    fun write(token: String)

    @Throws(Exception::class)
    fun clear()
}
