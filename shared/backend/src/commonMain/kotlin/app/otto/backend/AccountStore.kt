package app.otto.backend

interface AccountStore {
    fun read(): String?

    fun write(account: String)

    fun clear()
}
