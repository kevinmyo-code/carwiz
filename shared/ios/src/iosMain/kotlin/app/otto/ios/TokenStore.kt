package app.otto.ios

interface TokenStore {
    fun read(): String?

    fun write(token: String)

    fun clear()
}
