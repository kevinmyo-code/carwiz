package app.otto.voice

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

private const val CONNECT_TIMEOUT_S = 10L
private const val READ_TIMEOUT_S = 30L

internal fun ottoHttpClient(): OkHttpClient =
    OkHttpClient.Builder()
        .connectTimeout(CONNECT_TIMEOUT_S, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS)
        .socketFactory(NoDelaySockets)
        .build()
