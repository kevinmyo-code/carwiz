package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.LeakingFluid
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class FluidLeakToolTest {
    private val valveCover = FluidLeakFacts("Valve cover gasket", LeakingFluid.EngineOil, "Look along the edge of the valve cover.", "gti-valve-cover")
    private val filterHousing = FluidLeakFacts("Oil filter housing", LeakingFluid.EngineOil, "Look at the front of the engine.", null)
    private val waterPump = FluidLeakFacts("Water pump", LeakingFluid.Coolant, "Look below the intake manifold.", "gti-water-pump")
    private val everySpot = listOf(valveCover, filterHousing, waterPump)

    private fun call(fluid: String?) = ModelEvent.ToolCall("check_fluid_leak", listOfNotNull(fluid?.let { "fluid" to it }).toMap())

    private suspend fun answer(fluid: String?, leaks: List<FluidLeakFacts> = everySpot, car: CarSnapshot = gtiWithACatalystCode): String =
        OttoTool.answer(call(fluid), toolPorts(leaks = FakeFluidLeakBook(leaks), car = car), Units.UsCustomary, Instant.DISTANT_PAST, TimeZone.UTC).told

    private fun gtiWith(details: CarDetails) = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(details = details))

    @Test
    fun aCoveredCarGetsTheWarningThenItsSpotsInOrderThenHowToCheck() = runTest {
        assertEquals(
            listOf(
                "Say this first: Check the oil level, on the dipstick or the car's display, and top it up before driving. " +
                    "A leak onto the exhaust is a fire risk, so if there is smoke, stop and get the car towed.",
                "The app's checked engine oil leak spots for the 2019 VOLKSWAGEN Golf GTI, in the order to check them:",
                "1. Valve cover gasket: Look along the edge of the valve cover. Guide: gti-valve-cover.",
                "2. Oil filter housing: Look at the front of the engine.",
                "How to check: look only while the car is parked with the engine off and cool. If the user is driving, offer to start once they have stopped. Never send them under a car that only a jack holds up.",
                "Give one spot at a time and wait for the user to look. Fluid runs down and back, so ask for the highest wet point, not the drip.",
                "Ask for a photo of the spot. Then say what the photo shows and how sure you are.",
                "Never say a part is leaking until the user has looked and what they see matches its spot.",
                "When a spot matches and names a guide, offer it, then call repair_guide with that id.",
                "If no spot matches, say so, and say a shop can find the leak with UV dye.",
            ),
            answer("engine_oil").lines(),
        )
    }

    @Test
    fun spotsWithNoGuideSayNothingAboutOne() = runTest {
        val said = answer("engine_oil", listOf(filterHousing))
        assertTrue("1. Oil filter housing: Look at the front of the engine.\n" in said, said)
        assertFalse("repair_guide" in said || "Guide:" in said, said)
    }

    @Test
    fun everyFluidOpensWithItsOwnWarning() = runTest {
        val warnings = mapOf(
            "engine_oil" to listOf("Check the oil level", "if there is smoke, stop and get the car towed"),
            "coolant" to listOf("Never open the coolant cap while the engine is hot", "pull over and stop the engine", "keep pets and children away"),
            "transmission_fluid" to listOf("make the gears slip", "get the level checked before a long drive"),
            "gear_oil" to listOf("damage the gears", "get the level checked before a long drive"),
            "power_steering_fluid" to listOf("make the steering heavy", "get the level checked before a long drive"),
            "brake_fluid" to listOf("Do not drive the car", "Get it towed"),
            "fuel" to listOf("Do not start or drive the car", "Keep flames and sparks away", "get it towed"),
            "water" to listOf("normal after using the A/C"),
        )
        assertEquals(LeakingFluid.entries.size, warnings.size)
        warnings.forEach { (fluid, words) ->
            val first = answer(fluid).lines().first()
            assertTrue(first.startsWith("Say this first: "), first)
            words.forEach { assertTrue(it in first, "$fluid: $first") }
        }
    }

    @Test
    fun waterHasNothingToCheckUnlessItIsNotWater() = runTest {
        val said = answer("water").lines()
        assertEquals(2, said.size, said.toString())
        assertTrue("call check_fluid_leak again with not_sure" in said.last(), said.last())
    }

    @Test
    fun notSureTellsTheFluidsApartAndListsEverySpotWithItsFluid() = runTest {
        val said = answer("not_sure")
        val first = said.lines().first()
        assertTrue("If it smells of fuel: Do not start or drive the car." in first && "If it may be brake fluid: Do not drive the car" in first, first)
        listOf(
            "- engine oil: brown to black and slick.",
            "- coolant: green, orange, pink, or blue, with a sweet smell.",
            "- transmission fluid: red to brown, from an automatic transmission.",
            "- gear oil: thick, with a strong sulfur smell.",
            "- power steering fluid: red or amber.",
            "- brake fluid: clear to amber and slick, near a wheel or on the pedal side.",
            "- fuel: smells of fuel and evaporates.",
            "- water: clear, with no smell, under the passenger side after using the A/C, which is normal.",
            "1. Valve cover gasket (engine oil): Look along the edge of the valve cover. Guide: gti-valve-cover.",
            "2. Oil filter housing (engine oil): Look at the front of the engine.",
            "3. Water pump (coolant): Look below the intake manifold. Guide: gti-water-pump.",
        ).forEach { assertTrue(it in said.lines(), "$it\n$said") }
        assertTrue("call check_fluid_leak again with it for its own warning" in said, said)
    }

    @Test
    fun aCarWithNoSpotForTheFluidIsToldSoAndOnlyHedgedGeneralPlacesAreAllowed() = runTest {
        val said = answer("transmission_fluid")
        assertTrue("The app has no checked transmission fluid leak spots for the 2019 VOLKSWAGEN Golf GTI. Say so." in said, said)
        assertTrue("only if you say they are general and not checked for this car" in said, said)
        assertTrue("How to check:" in said, said)
        assertFalse("Valve cover" in said || "not known yet" in said || "repair_guide" in said, said)
    }

    @Test
    fun aCarMissingADetailIsAskedForItAndStillGetsTheWarning() = runTest {
        val noYear = answer("engine_oil", emptyList(), gtiWith(CarDetails("VOLKSWAGEN", "Golf GTI", null, null, null)))
        assertTrue(noYear.startsWith("Say this first: Check the oil level"), noYear)
        assertTrue("the car's year is not known yet." in noYear, noYear)
        assertTrue("send it with save_car_details, then call check_fluid_leak again" in noYear, noYear)
        val noEngine = answer("engine_oil", emptyList(), gtiWith(CarDetails("VOLKSWAGEN", "Golf GTI", 2019, null, null)))
        assertTrue("the car's engine size is not known yet." in noEngine, noEngine)
        assertTrue("the car's make, model, and year are not known yet." in answer("fuel", emptyList(), CarSnapshot.NoCar))
    }

    @Test
    fun aGuestCarIsLookedUpByItsOwnDetailsAndNamesNoGuide() = runTest {
        val book = FakeFluidLeakBook(everySpot)
        val garage = FakeCarTools(snapshot = gtiWithACatalystCode, fluidLeaks = book)
        val guest = CarDetails("Chrysler", "Pacifica", 2019, null, null)
        val tools = CallCarTools(garage, noGuestReads, { TimeZone.UTC }, start = CallCar.Guest(GuestCar(guest, GuestReason.Friend)))
        val said = tools.run(call("engine_oil"), KnownIssues(FakeVehicleKnowledge())).told
        assertEquals(listOf(guest), book.asked)
        assertTrue("engine oil leak spots for the 2019 Chrysler Pacifica" in said && "1. Valve cover gasket:" in said, said)
        assertFalse("Guide:" in said || "repair_guide" in said, said)
        assertEquals(emptyList(), garage.ran)
    }

    @Test
    fun aGuestCarMissingADetailIsAskedForItThroughTheGuestTool() = runTest {
        val garage = FakeCarTools(snapshot = gtiWithACatalystCode, fluidLeaks = FakeFluidLeakBook(emptyList()))
        val said = CallCarTools(garage, noGuestReads, { TimeZone.UTC }, start = CallCar.Guest(GuestCar.NoDetails)).run(call("coolant"), KnownIssues(FakeVehicleKnowledge())).told
        assertTrue("send it with use_another_car" in said, said)
        assertFalse("save_car_details" in said, said)
    }

    @Test
    fun aFluidTheToolDoesNotKnowIsRefusedWithTheOnesItDoes() = runTest {
        val refusal = "No leak check: fluid must be one of engine_oil, coolant, transmission_fluid, gear_oil, power_steering_fluid, brake_fluid, fuel, water, not_sure."
        assertEquals(refusal, answer("oil"))
        assertEquals(refusal, answer(null))
    }

    @Test
    fun theLeakCheckIsOfferedOnEveryCarWithOrWithoutAnAdapter() {
        listOf(CarSnapshot.NoCar, gtiNotSetUp, gtiWithACatalystCode, CarSnapshot.Guest(GuestCar.NoDetails)).forEach { car ->
            listOf(AdapterSeen.Never, obdLinkConnected).forEach { adapter ->
                val state = BriefState(car, adapter, Units.UsCustomary)
                assertTrue(OttoTool.CheckFluidLeak in ToolOffer.of(state, emptyList()), "$car $adapter")
                assertTrue("leak-check" in OttoBrief.compose(state).topics, "$car $adapter")
            }
        }
    }
}
