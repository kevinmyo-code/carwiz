package app.otto.ios

import app.otto.garage.ReportSealer
import app.otto.garage.SealedReports
import app.otto.garage.Sha256
import app.otto.garage.Spreadsheet
import app.otto.obd.DebugLog
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSData

class PhoneReports internal constructor(sealer: ReportSealer, private val scope: CoroutineScope, log: DebugLog) {
    private val reports = SealedReports(sealer, CommonCryptoSha256, log)

    val checkPage: String get() = reports.checkPage

    fun seal(pdf: NSData, onAnswer: (NSData?) -> Unit) {
        scope.launch { onAnswer(reports.sealed(pdf.toByteArray())?.toNsData()) }
    }

    fun csv(rows: List<List<String>>): String = Spreadsheet.csv(rows)
}

@OptIn(ExperimentalForeignApi::class)
private object CommonCryptoSha256 : Sha256 {
    override fun of(bytes: ByteArray): ByteArray {
        require(bytes.isNotEmpty()) { "an empty file has no fingerprint worth sealing" }
        val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
        bytes.usePinned { from -> digest.usePinned { to -> CC_SHA256(from.addressOf(0), bytes.size.convert(), to.addressOf(0)) } }
        return digest.asByteArray()
    }
}
