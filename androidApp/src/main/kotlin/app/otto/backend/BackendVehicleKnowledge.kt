package app.otto.backend

import app.otto.voice.KnowledgeLookup
import app.otto.voice.VehicleKey
import app.otto.voice.VehicleKnowledge
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

class BackendVehicleKnowledge(private val client: OkHttpClient, backend: String) : VehicleKnowledge {
    private val knowledge = "${backend.trimEnd('/')}/vehicle_knowledge".toHttpUrl()

    override suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup = withContext(Dispatchers.IO) {
        val url = knowledge.newBuilder()
            .addQueryParameter("make", vehicle.make)
            .addQueryParameter("model", vehicle.model)
            .addQueryParameter("model_year", vehicle.year.toString())
            .build()
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                knowledgeLookup(response.code, response.body?.string().orEmpty())
            }
        } catch (_: IOException) {
            KnowledgeLookup.Unavailable("the backend could not be reached")
        }
    }
}
