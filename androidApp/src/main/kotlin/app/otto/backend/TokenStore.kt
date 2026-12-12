package app.otto.backend

interface TokenStore {
    fun read(): String?

    fun write(token: String)

    fun clear()
}
