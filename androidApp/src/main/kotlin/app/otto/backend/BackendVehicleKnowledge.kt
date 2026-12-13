package app.otto.backend

import app.otto.voice.KnowledgeLookup
import app.otto.voice.VehicleKey
import app.otto.voice.VehicleKnowledge
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

class BackendVehicleKnowledge(private val client: OkHttpClient, backend: String) : VehicleKnowledge {
    private val knowledge = "${backend.trimEnd('/')}/vehicle_knowledge".toHttpUrl()
    private val unreachable = KnowledgeLookup.Unavailable("the backend could not be reached")

    override suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup {
        val url = knowledge.newBuilder()
            .addQueryParameter("make", vehicle.make)
            .addQueryParameter("model", vehicle.model)
            .addQueryParameter("model_year", vehicle.year.toString())
            .build()
        return client.newCall(Request.Builder().url(url).build()).lookUp()
    }

    private suspend fun Call.lookUp(): KnowledgeLookup = suspendCancellableCoroutine { waiting ->
        waiting.invokeOnCancellation { cancel() }
        enqueue(
            object : Callback {
                override fun onFailure(call: Call, e: IOException) = waiting.resume(unreachable)

                override fun onResponse(call: Call, response: Response) = waiting.resume(read(response))
            },
        )
    }

    private fun read(response: Response): KnowledgeLookup = try {
        response.use { knowledgeLookup(it.code, it.body?.string().orEmpty()) }
    } catch (_: IOException) {
        unreachable
    }
}
