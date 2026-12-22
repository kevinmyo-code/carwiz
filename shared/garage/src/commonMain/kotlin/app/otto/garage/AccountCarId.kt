package app.otto.garage

import app.otto.model.CarId
import kotlin.jvm.JvmInline

@JvmInline
value class AccountCarId(val value: String)

val SavedCar.accountId: AccountCarId get() = syncedAs ?: AccountCarId(id.value)

fun Garage.accountIdOf(car: CarId): AccountCarId? = car(car)?.accountId

fun Garage.carSyncedAs(id: AccountCarId): CarId? = cars.firstOrNull { it.accountId == id }?.id
