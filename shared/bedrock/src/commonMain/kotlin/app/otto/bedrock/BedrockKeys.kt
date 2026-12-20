package app.otto.bedrock

data class BedrockKey(val key: String, val region: String)

fun interface BedrockKeys {
    suspend fun current(): BedrockKey

    suspend fun region(): String = current().region
}
