package app.otto.garage

interface StandingRadio {
    fun connect(address: String)

    fun cancel(address: String)
}
