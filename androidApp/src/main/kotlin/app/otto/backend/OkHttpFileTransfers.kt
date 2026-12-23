package app.otto.backend

import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody

class OkHttpFileTransfers(client: OkHttpClient) : FileTransfers {
    private val client = client.newBuilder().writeTimeout(WRITE_TIMEOUT_S, TimeUnit.SECONDS).readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS).build()

    override suspend fun send(file: String, url: String, headers: Map<String, String>): HttpAnswer = runInterruptible(Dispatchers.IO) {
        client.newCall(asking(url, headers).put(File(file).asRequestBody()).build()).execute().use { HttpAnswer(it.code, it.body?.string().orEmpty()) }
    }

    override suspend fun fetch(url: String, headers: Map<String, String>, into: String): Int = runInterruptible(Dispatchers.IO) {
        client.newCall(asking(url, headers).get().build()).execute().use { response ->
            if (response.isSuccessful) File(into).outputStream().use { out -> response.body?.byteStream()?.copyTo(out) }
            response.code
        }
    }

    private fun asking(url: String, headers: Map<String, String>) = Request.Builder().url(url).apply { headers.forEach { (name, value) -> header(name, value) } }

    private companion object {
        const val WRITE_TIMEOUT_S = 30L
        const val READ_TIMEOUT_S = 60L
    }
}
