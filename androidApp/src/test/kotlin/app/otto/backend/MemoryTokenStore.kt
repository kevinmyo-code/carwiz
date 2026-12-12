package app.otto.backend

class MemoryTokenStore(var token: String? = null) : TokenStore {
    override fun read() = token

    override fun write(token: String) {
        this.token = token
    }

    override fun clear() {
        token = null
    }
}
