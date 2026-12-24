package app.otto.sims

import java.util.Locale
import kotlin.math.roundToLong

@JvmInline
value class NanoUsd(val nanos: Long) : Comparable<NanoUsd> {
    val usd: Double get() = nanos / PER_USD

    operator fun plus(other: NanoUsd) = NanoUsd(nanos + other.nanos)

    operator fun minus(other: NanoUsd) = NanoUsd(nanos - other.nanos)

    override fun compareTo(other: NanoUsd) = nanos.compareTo(other.nanos)

    override fun toString() = "$" + "%.4f".format(Locale.ROOT, usd)

    companion object {
        private const val PER_USD = 1e9
        val NONE = NanoUsd(0)

        fun ofUsd(usd: Double) = NanoUsd((usd * PER_USD).roundToLong())
    }
}

data class TokensUsed(val input: Int, val cacheWrite: Int, val cacheRead: Int, val output: Int) {
    companion object {
        val NONE = TokensUsed(0, 0, 0, 0)
    }
}

class ModelPrices private constructor(private val inputUsd: Double, private val cacheWriteUsd: Double, private val cacheReadUsd: Double, private val outputUsd: Double) {
    fun cost(used: TokensUsed) =
        NanoUsd.ofUsd((used.input * inputUsd + used.cacheWrite * cacheWriteUsd + used.cacheRead * cacheReadUsd + used.output * outputUsd) / PRICED_TOKENS)

    companion object {
        private const val PRICED_TOKENS = 1_000_000

        private val BY_MODEL = mapOf(
            "claude-haiku-5-5" to ModelPrices(inputUsd = 0.10, cacheWriteUsd = 0.125, cacheReadUsd = 0.01, outputUsd = 0.50),
            "claude-opus-5-6" to ModelPrices(inputUsd = 4.00, cacheWriteUsd = 5.00, cacheReadUsd = 0.20, outputUsd = 20.00),
        )

        fun of(model: String): ModelPrices = requireNotNull(BY_MODEL[model]) { "no price for $model, so its spend cannot be capped. Add it to ModelPrices" }
    }
}
