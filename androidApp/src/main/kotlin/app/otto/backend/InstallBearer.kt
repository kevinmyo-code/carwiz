package app.otto.backend

import java.io.IOException
import okhttp3.Interceptor
import okhttp3.Response

class InstallBearer(private val token: InstallToken) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request().newBuilder().header("Authorization", "Bearer ${bearer()}").build())
        if (response.code == UNAUTHORIZED) token.forget()
        return response
    }

    private fun bearer(): String = try {
        token.value()
    } catch (e: IOException) {
        throw e
    } catch (e: Exception) {
        throw BackendRefused("the install token could not be read or saved", e)
    }

    private companion object {
        const val UNAUTHORIZED = 401
    }
}
