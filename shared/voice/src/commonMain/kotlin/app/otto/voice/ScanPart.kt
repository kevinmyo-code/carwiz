package app.otto.voice

object ScanPart {
    const val STORED_CODES = "stored codes"
    const val PENDING_CODES = "pending codes"

    internal fun missesCodes(notRead: List<String>): Boolean = notRead.any { STORED_CODES in it || PENDING_CODES in it }
}
