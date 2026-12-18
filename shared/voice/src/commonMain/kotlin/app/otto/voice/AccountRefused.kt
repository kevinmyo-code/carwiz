package app.otto.voice

class AccountRefused(val stop: AccountStop, cause: Exception) : Exception("the ${stop.service} account can't serve calls: ${stop.reason}: ${cause.message}", cause)
