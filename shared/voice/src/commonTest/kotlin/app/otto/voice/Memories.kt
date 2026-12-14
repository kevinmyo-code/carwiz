package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant

val gtiId = CarId("GTI")

val civicId = CarId("Civic")

val lastWeek: Instant = Instant.parse("2026-12-05T09:00:00Z")

fun userFact(text: String, at: Instant = lastWeek, id: String = text) = Remembered.AboutUser(MemoryId(id), text, at, setOf(at))

fun carFact(text: String, car: CarId = gtiId, at: Instant = lastWeek, id: String = text) = Remembered.AboutCar(MemoryId(id), text, at, setOf(at), car)

fun openIssue(text: String, car: CarId = gtiId, at: Instant = lastWeek, id: String = text, state: IssueState = IssueState.Open) =
    Remembered.OpenIssue(MemoryId(id), text, at, setOf(at), car, state)

val remembersOilChanges = Recall.Known(
    user = listOf(userFact("Does their own oil changes")),
    cars = mapOf(gtiId to CarRecall(facts = emptyList(), issues = listOf(openIssue("Vibration above 60 mph")), lastCalls = emptyList())),
    unread = emptyList(),
)
