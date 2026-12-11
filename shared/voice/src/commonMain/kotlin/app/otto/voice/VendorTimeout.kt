package app.otto.voice

class VendorTimeout(val wait: VendorWait) : Exception("${wait.wire} gave no answer within ${wait.limitMs} ms")
