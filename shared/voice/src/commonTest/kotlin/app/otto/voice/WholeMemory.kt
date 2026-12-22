package app.otto.voice

import kotlin.time.Instant

const val FIRST_CALL = 1_796_893_200_000L
const val SECOND_CALL = 1_796_900_400_000L
const val THIRD_CALL = 1_796_979_600_000L

fun callAt(ms: Long): Instant = Instant.fromEpochMilliseconds(ms)

private fun wording(ms: Long, text: String, resolved: Long? = null, words: Boolean = false, state: Boolean = false) =
    CallWording(callAt(ms), text, resolved?.let(::callAt), wordsChanged = words, stateChanged = state)

private val first = callAt(FIRST_CALL)

val nightDriver = Remembered.AboutUser(
    MemoryId("night"),
    "Drives at night, \"always\"",
    first,
    setOf(callAt(SECOND_CALL), first),
    listOf(wording(SECOND_CALL, "Drives at night, \"always\""), wording(FIRST_CALL, "Drives at night, \"always\"", words = true, state = true)),
)

val winterTyres = Remembered.AboutCar(MemoryId("tyres"), "Runs winter tyres, é", first, setOf(first), gtiId, listOf(wording(FIRST_CALL, "Runs winter tyres, é", words = true, state = true)))

val shaking = Remembered.OpenIssue(
    MemoryId("shake"),
    "Shakes above 70 mph",
    first,
    setOf(first, callAt(THIRD_CALL)),
    gtiId,
    IssueState.Open,
    listOf(wording(FIRST_CALL, "Shakes above 60 mph", words = true, state = true), wording(THIRD_CALL, "Shakes above 70 mph", words = true)),
    NextCallAsk("Is it still shaking on the highway?", callAt(THIRD_CALL)),
)

val fixedSqueal = Remembered.OpenIssue(
    MemoryId("squeal"),
    "Brakes squeal",
    first,
    setOf(first, callAt(SECOND_CALL)),
    civicId,
    IssueState.Resolved(callAt(SECOND_CALL)),
    listOf(wording(FIRST_CALL, "Brakes squeal", words = true, state = true), wording(SECOND_CALL, "Brakes squeal", resolved = SECOND_CALL, state = true)),
)

val beforeWordings = Remembered.OpenIssue(MemoryId("old"), "Leaks oil", first, setOf(first, callAt(SECOND_CALL)), civicId, IssueState.Open)

val everyTrait: Map<ProfileSlot, ProfileTrait> = listOf(
    ProfileChoice.DoesBasics,
    ProfileChoice.HandTools,
    ProfileChoice.Short,
    ProfileChoice.Shop,
    RepairBudget(500),
    PreferredShop("Joe's Garage", "Springfield"),
).associate { it.slot to ProfileTrait(it, first) }

val wholeMemory = MemoryStore(
    listOf(nightDriver, winterTyres, shaking, fixedSqueal, beforeWordings),
    listOf(CallNote(first, gtiId, "Asked about a shake"), CallNote(callAt(SECOND_CALL), null, "Asked about nothing")),
    mapOf(first to DistillState.Done, callAt(SECOND_CALL) to DistillState.Done),
    everyTrait,
)
