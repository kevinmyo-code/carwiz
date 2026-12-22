package app.otto.voice

import app.otto.model.BodyStyle
import app.otto.model.Build
import app.otto.model.Cab
import app.otto.model.Candidate
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.DecodeWarning
import app.otto.model.Drive
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Gearbox
import app.otto.model.Induction
import app.otto.model.Plant
import app.otto.model.Transmission
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.TimeZone

class ExactCarFactsTest {
    private val nothingRemembered = Recall.Known.Nothing
    private val bmw = CarDetails("BMW", "335i", 2011, null, Fuel.Gasoline)
    private val n55 = Engine.Combustion(3.0, 6, code = "N55", induction = Induction.Turbocharged)

    private val doubtfulEngine =
        "- The engine code comes from that doubtful VIN decode, so the exact engine is not certain. " +
            "If you mention a weak point, say you are not sure it applies to this car's engine."

    private fun facts(setup: CarSetup): String =
        OttoBrief.facts(CarSnapshot.NotScanned("Bimmer", setup, id = CarId("Bimmer")), AdapterSeen.Before, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, TimeZone.UTC)

    private fun lines(setup: CarSetup): List<String> = facts(setup).lines()

    @Test
    fun aSettledCarGivesItsEngineCodeInductionAndBuild() {
        val build = Build(trim = "Sport", series = "E90", body = BodyStyle.Sedan, drive = Drive.RearWheel, transmission = Transmission(Gearbox.Automatic, 6))
        val lines = lines(CarSetup(bmw.copy(engine = n55, build = build), null, emptyList()))
        assertTrue("- Details: 2011 BMW 335i, 3.0 L engine with 6 cylinders, engine code N55, turbocharged, gasoline." in lines, lines.joinToString("\n"))
        assertTrue("- Build: Sport trim, series E90, sedan, 6-speed automatic transmission, rear-wheel drive." in lines, lines.joinToString("\n"))
        assertTrue("- The exact engine is known, so a weak point you mention can be one reported for this engine." in lines, lines.joinToString("\n"))
    }

    @Test
    fun theBuildLineGivesTheCabThePowerWhenNewAndThePlant() {
        val build = Build(drive = Drive.FourWheel, cab = Cab.Crew, horsepower = 365, plant = Plant("Dearborn", "Michigan", "United States"))
        val lines = lines(CarSetup(CarDetails("Ford", "F-150", 2016, Engine.Combustion(3.5, 6), Fuel.Gasoline, build), null, emptyList()))
        assertTrue("- Build: four-wheel drive, crew cab, 365 horsepower when new, built in Dearborn, Michigan." in lines, lines.joinToString("\n"))
    }

    @Test
    fun aWrongCheckDigitTellsOttoTheDecodeMayBeWrongAndTheEngineIsNotCertain() {
        val facts = facts(CarSetup(bmw.copy(engine = n55), null, emptyList(), decodeWarnings = setOf(DecodeWarning.CheckDigitWrong)))
        assertTrue(
            "- The VIN decode may be wrong: the VIN's check digit does not match the rest of it. " +
                "Do not treat the details it gave, the engine above all, as certain." in facts,
            facts,
        )
        assertTrue(doubtfulEngine in facts, facts)
        assertTrue("The exact engine is known" !in facts, facts)
    }

    @Test
    fun aWrongModelYearTellsOttoTheDecodeMayBeWrongAndTheEngineIsNotCertain() {
        val facts = facts(CarSetup(bmw.copy(engine = n55), null, emptyList(), decodeWarnings = setOf(DecodeWarning.ModelYearWrong)))
        assertTrue(
            "- The VIN decode may be wrong: the model year in the VIN may be wrong. " +
                "Do not treat the details it gave, the engine above all, as certain." in facts,
            facts,
        )
        assertTrue(doubtfulEngine in facts, facts)
        assertTrue("The exact engine is known" !in facts, facts)
    }

    @Test
    fun bothWarningsAreNamedInOneCaveat() {
        val warnings = setOf(DecodeWarning.ModelYearWrong, DecodeWarning.CheckDigitWrong)
        val lines = lines(CarSetup(bmw.copy(engine = n55), null, emptyList(), decodeWarnings = warnings))
        assertEquals(
            "- The VIN decode may be wrong: the VIN's check digit does not match the rest of it and the model year in the VIN may be wrong. " +
                "Do not treat the details it gave, the engine above all, as certain.",
            lines.single { it.startsWith("- The VIN decode") },
        )
    }

    @Test
    fun aCleanDecodeGivesNoCaveat() {
        assertTrue("VIN decode" !in facts(CarSetup(bmw.copy(engine = n55), null, emptyList())))
    }

    @Test
    fun aCarWithNoKnownBuildGivesNoBuildLine() {
        assertTrue(lines(CarSetup(bmw, null, emptyList())).none { it.startsWith("- Build:") })
    }

    @Test
    fun anUnsettledCarTellsOttoToSayHeIsNotSureAWeakPointApplies() {
        val facts = facts(CarSetup(bmw.copy(engine = Engine.Combustion(3.0, 6)), null, emptyList()))
        assertTrue("- The exact engine variant is not known. If you mention a weak point, say you are not sure it applies to this car's engine." in facts, facts)
    }

    @Test
    fun aCarWithNoModelYetSaysNothingAboutTheVariant() {
        val facts = facts(CarSetup(CarDetails.None, null, emptyList()))
        assertTrue("variant" !in facts && "weak point" !in facts, facts)
    }

    @Test
    fun anAmbiguousCarTellsOttoToAskOneQuestionWithTheRealOptionsAndNeverGuess() {
        val candidates = listOf(
            Candidate(Engine.Combustion(3.0, 6, induction = Induction.Turbocharged), Build(transmission = Transmission(Gearbox.Automatic, 8))),
            Candidate(Engine.Combustion(2.5, 6)),
        )
        val facts = facts(CarSetup(bmw, null, emptyList(), candidates = candidates))
        assertTrue(
            "- The exact variant is not settled. It is one of these: 3.0 L engine with 6 cylinders, turbocharged, 8-speed automatic transmission; " +
                "2.5 L engine with 6 cylinders. Before you speak of weak points or anything else that depends on the variant, ask the user one " +
                "question that names these options, and never guess which one it is." in facts,
            facts,
        )
    }

    @Test
    fun anEngineCodeOutranksTheCandidates() {
        val candidates = listOf(Candidate(Engine.Combustion(3.0, 6)), Candidate(Engine.Combustion(2.5, 6)))
        val facts = facts(CarSetup(bmw.copy(engine = n55), null, emptyList(), candidates = candidates))
        assertTrue("not settled" !in facts, facts)
    }

    @Test
    fun theInstructionsSayAWeakPointOfAnyCarIsCommonlyReportedNeverADiagnosisAndNameItsSource() {
        val instructions = OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, Units.UsCustomary)).text
        listOf(
            "You may mention a well-known weak point of an engine or chassis, on the user's car or any car the user names",
            "say it as commonly reported on that engine or chassis, never as a diagnosis of a car",
            "though I can't tell if yours has it without a closer look",
            "For any car, say whether the weak point comes from your general knowledge, in words like \"from what I know of that engine\", or from NHTSA data",
            "name NHTSA only when the car facts give NHTSA data for this car.",
            "If the car facts do not settle which engine or variant the car has, say you are not sure the weak point applies.",
        ).forEach { assertTrue(it in instructions, it) }
    }

    @Test
    fun aGearboxWithNoKnownSpeedsIsNamedAlone() {
        val lines = lines(CarSetup(bmw.copy(build = Build(transmission = Transmission(Gearbox.Cvt, null))), null, emptyList()))
        assertEquals("- Build: CVT transmission.", lines.single { it.startsWith("- Build:") })
    }
}
