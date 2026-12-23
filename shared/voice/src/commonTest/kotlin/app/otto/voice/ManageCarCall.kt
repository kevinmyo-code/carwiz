package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin
import kotlin.random.Random
import kotlin.time.Instant
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.TimeZone

internal val gti = OwnCar(CarId("gti"), "GTI", CarDetails("Volkswagen", "Golf GTI", 2015, null, null))
internal val accord = OwnCar(CarId("accord"), "Accord", CarDetails("Honda", "Accord", 2018, null, null))
internal val truck = OwnCar(CarId("truck"), "2016 Ford F-150", CarDetails("Ford", "F-150", 2016, null, null))

internal val foundPacifica = GuestScan(
    at = Instant.parse("2026-12-14T15:00:00Z"),
    vin = GuestVin.LookedUp(Vin.parse("2C4RC1BG0KR123456")!!, VinLookup.Decoded(CarDetails("Chrysler", "Pacifica", 2019, null, null))),
    codes = listOf(CarCode("P0300", "Random/multiple cylinder misfire detected")),
    storedCodesRead = true,
    notRead = emptyList(),
    frame = StoredFrame.NoneStored,
    odometer = GuestOdometer.NotRead("the car does not report its odometer"),
)

internal class ManageCarCall(private val test: TestScope, val cars: FakeOwnCars = FakeOwnCars(gti, accord, truck), start: CallCar = CallCar.Garage) {
    val log = mutableListOf<String>()
    val reads = FakeGuestReads(GuestRead.Read(foundPacifica))
    var adapter: AdapterSeen = AdapterSeen.Before
    val saves = mutableListOf<Pair<String?, ModelEvent.ToolCall>>()
    private val rounds = ArrayDeque<List<ModelEvent>>()
    private val asked = mutableListOf<ModelRequest>()

    private val garage = object : CarTools by FakeCarTools() {
        override fun car(): CarSnapshot = cars.snapshot

        override fun cardOwner(): CardOwner = CardOwner.of(car())

        override fun onCall(): CarOnCall = CarOnCall(car(), cardOwner())

        override fun adapter(): AdapterSeen = adapter

        override val ownCars: OwnCars = cars

        override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer {
            saves += car().name to call
            return ToolAnswer.Told("Saved.")
        }
    }

    val tools = CallCarTools(garage, reads, { TimeZone.UTC }, start = start)

    private val model = object : LanguageModel {
        override suspend fun warmUp() = Unit

        override fun stream(request: ModelRequest) = flow {
            asked += request
            (rounds.removeFirstOrNull() ?: listOf(ModelEvent.Text("Okay."))).forEach { emit(it) }
        }
    }

    private val answerer = ModelAndTools(
        model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(test.testScheduler.timeSource, RecentTurnMarks()), unusedConsultant, log::add,
        SaveConfirmations(Random(1)), FeedbackTool(FakeFeedbackBox(), RecentTurnMarks(), log::add),
        { TimeZone.UTC },
    )

    suspend fun says(words: String, vararg calls: ModelEvent.ToolCall): List<String> {
        if (calls.isNotEmpty()) rounds += calls.toList()
        answerer.answer(ModelMessage.UserSaid(words)).words()
        return asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().takeLast(calls.size).map { it.result }
    }

    suspend fun manage(vararg arguments: Pair<String, String>, saying: String = "Please do that."): String = says(saying, manageCar(*arguments)).single()

    fun interrupted() = answerer.interrupted()

    fun manageCar(vararg arguments: Pair<String, String>) = ModelEvent.ToolCall(OttoTool.ManageCar.toolName, arguments.toMap())
}
