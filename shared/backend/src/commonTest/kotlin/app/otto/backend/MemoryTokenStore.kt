package app.otto.backend

class MemoryTokenStore(var token: String? = null) : TokenStore {
    var readFails: Exception? = null
    var writeFails: Exception? = null
    var clearFails: Exception? = null
    var dropsWrites = false

    override fun read(): String? {
        readFails?.let { throw it }
        return token
    }

    override fun write(token: String) {
        writeFails?.let { throw it }
        if (!dropsWrites) this.token = token
    }

    override fun clear() {
        clearFails?.let { throw it }
        token = null
    }
}
