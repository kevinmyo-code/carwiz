package app.otto.backend

interface FileTransfers {
    suspend fun send(file: String, url: String, headers: Map<String, String>): HttpAnswer

    suspend fun fetch(url: String, headers: Map<String, String>, into: String): Int
}
