package app.otto.sync

import kotlinx.serialization.json.JsonPrimitive

private const val RECEIPT = "phone"

internal fun receiptKey(phone: String): PartKey = partKey(RECEIPT, phone)

internal val PartKey.isReceipt: Boolean get() = names.first() == RECEIPT

internal fun RecordSeal.receipt(phone: String, push: String): SealedRecord {
    val key = receiptKey(phone)
    return SealedRecord(id(key), seal(id(key), plain(key, JsonPrimitive(push))))
}

internal fun RecordSeal.noReceipt(phone: String): SealedRecord = SealedRecord(id(receiptKey(phone)), sealed = null)
