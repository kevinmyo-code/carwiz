package app.otto.backend

interface TokenStore {
    @Throws(Exception::class)
    fun read(): String?

    @Throws(Exception::class)
    fun write(token: String)

    @Throws(Exception::class)
    fun clear()
}
