package app.otto.voice

sealed class VendorTrouble(val wait: VendorWait, message: String, cause: Throwable? = null) : Exception(message, cause)

class NoWordsHeard : VendorTrouble(VendorWait.SpeechToTextFinal, "speech to text heard no words")

class NothingHeard(val missed: VendorTrouble) : VendorTrouble(missed.wait, "speech to text heard nothing: ${missed.message}", missed)

class VendorTimeout(wait: VendorWait) : VendorTrouble(wait, "${wait.wire} gave no answer within ${wait.limitMs} ms")

class VendorFailure(wait: VendorWait, cause: Exception) : VendorTrouble(wait, "${wait.wire} failed: ${describe(cause)}", cause) {
    companion object {
        fun describe(cause: Exception) = "${cause::class.simpleName}: ${cause.message}"
    }
}
