package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.voice.demo.NoOwnCars

interface CarTools {
    fun car(): CarSnapshot

    fun adapter(): AdapterSeen

    fun units(): Units

    fun live(): LiveWindow

    fun guestLive(guest: CarDetails): LiveWindow = live()

    fun cardOwner(): CardOwner = CardOwner.of(car())

    fun onCall(): CarOnCall = car().let { CarOnCall(it, CardOwner.of(it)) }

    fun leakMap(car: CarDetails): LeakMap? = null

    val fluidLeaks: FluidLeakBook

    val ownCars: OwnCars get() = NoOwnCars

    suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer

    fun confirmInGuest(): Boolean = false

    suspend fun quickCheckOffered()

    fun setupDue(trigger: SetupTrigger): Boolean = false

    suspend fun setupOwed(trigger: SetupTrigger): SetupResult? = null

    suspend fun clearCheck(): ClearStart = ClearStart.Stopped(ClearStop.NoAdapter)

    suspend fun clearCodes(): ClearOutcome = ClearOutcome.Stopped(ClearStop.NoAdapter)

    suspend fun deleteService(target: NumberedEntry): LogChange = LogChange.NoCar

    suspend fun setInterval(item: ServiceItem, interval: ServiceInterval): Logged = Logged.NoCar
}
