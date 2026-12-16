package app.otto.backend

class MemoryTokenStore(var token: String? = null) : TokenStore {
    var readFails: Exception? = null
    var writeFails: Exception? = null
    var clearFails: Exception? = null

    override fun read(): String? {
        readFails?.let { throw it }
        return token
    }

    override fun write(token: String) {
        writeFails?.let { throw it }
        this.token = token
    }

    override fun clear() {
        clearFails?.let { throw it }
        token = null
    }
}
