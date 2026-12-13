package app.otto.backend

import okhttp3.OkHttpClient
import okhttp3.Request

class BackendInstallRemoval(private val client: OkHttpClient, backend: String) : InstallRemoval {
    private val install = "${backend.trimEnd('/')}/install"

    override fun remove(token: String) {
        val request = Request.Builder().url(install).delete().header("Authorization", "Bearer $token").build()
        client.newCall(request).execute().use { response ->
            if (response.code !in GONE) throw BackendRefused("install deletion answered ${response.code}")
        }
    }

    private companion object {
        val GONE = setOf(204, 401)
    }
}
