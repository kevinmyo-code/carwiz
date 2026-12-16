package app.otto.backend

import java.io.IOException
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

class InstallBearer(private val token: InstallToken) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val (name, value) = BearerHeader.header(bearer())
        val response = chain.proceed(chain.request().newBuilder().header(name, value).build())
        if (response.code == BearerHeader.REFUSED) token.forget()
        return response
    }

    private fun bearer(): String = try {
        runBlocking { token.value() }
    } catch (e: IOException) {
        throw e
    } catch (e: Exception) {
        throw BackendRefused("the install token could not be read or saved", e)
    }
}
