package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.jvm.JvmInline

@JvmInline
value class ReportSeal private constructor(val value: String) {
    companion object {
        private val PRINTABLE = Regex("[!-~]{1,1000}")

        fun of(value: String): ReportSeal? = value.takeIf(PRINTABLE::matches)?.let(::ReportSeal)
    }
}

sealed interface SealAnswer {
    data class Sealed(val seal: ReportSeal) : SealAnswer

    data class NotSealed(val why: String) : SealAnswer
}

interface ReportSealer {
    val checkPage: String

    suspend fun seal(sha256: String): SealAnswer
}

fun interface Sha256 {
    fun of(bytes: ByteArray): ByteArray
}

class SealedReports(private val sealer: ReportSealer, private val sha256: Sha256, private val log: DebugLog) {
    val checkPage: String get() = sealer.checkPage

    suspend fun sealed(pdf: ByteArray): ByteArray? = when (val answer = sealer.seal(sha256.of(pdf).toHexString())) {
        is SealAnswer.Sealed -> pdf + "$MARK${answer.seal.value}\n".encodeToByteArray()
        is SealAnswer.NotSealed -> {
            log.write(LogTopic.Garage, "a car history was not sealed: ${answer.why}")
            null
        }
    }

    private companion object {
        const val MARK = "\n%OTTO-SEAL "
    }
}
