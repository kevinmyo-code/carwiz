package app.otto.cartools

import app.otto.garage.playbook.BankFinding
import app.otto.garage.playbook.Bulletin
import app.otto.garage.playbook.CannotRunWhy
import app.otto.garage.playbook.Catalyst
import app.otto.garage.playbook.CodePlaybook
import app.otto.garage.playbook.FactoryManual
import app.otto.garage.playbook.FuelTrims
import app.otto.garage.playbook.IdleSpeed
import app.otto.garage.playbook.LiveTest
import app.otto.garage.playbook.LiveTestResult
import app.otto.garage.playbook.Measure
import app.otto.garage.playbook.Misfire
import app.otto.garage.playbook.OwnerReports
import app.otto.garage.playbook.OxygenSensorCheck
import app.otto.garage.playbook.Playbooks
import app.otto.garage.playbook.Preparation
import app.otto.garage.playbook.Segment
import app.otto.garage.playbook.SensorReadingCheck
import app.otto.garage.playbook.Thermostat
import app.otto.garage.playbook.VariantSource
import app.otto.garage.playbook.namesVacuumLeak
import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.obd.CodeMeaning
import app.otto.obd.CodeMeanings
import app.otto.obd.DtcCode
import app.otto.obd.LiveUnit
import app.otto.obd.OxygenSensorLayout
import app.otto.voice.Amount
import app.otto.voice.BankVerdict
import app.otto.voice.CarBulletin
import app.otto.voice.GuidedTest
import app.otto.voice.NamedAmount
import app.otto.voice.PlaybookFacts
import app.otto.voice.TestRun
import app.otto.voice.TestStep

internal fun playbookFacts(code: DtcCode, playbook: CodePlaybook, car: CarDetails, outcome: TestRun?, layout: OxygenSensorLayout, units: Units) = PlaybookFacts(
    code = code.value,
    meaning = when (val meaning = CodeMeanings.of(code, car.make)) {
        is CodeMeaning.Known -> meaning.text
        is CodeMeaning.MakerKnown -> makerListed(meaning)
        is CodeMeaning.MakerSpecific, CodeMeaning.Unknown -> null
    },
    alsoCovers = playbook.codes.filter { it != code }.map { it.value }.sorted(),
    causes = playbook.causes.map { it.text },
    fix = playbook.fix,
    costLowUsd = playbook.cost.lowUsd,
    costHighUsd = playbook.cost.highUsd,
    test = playbook.test?.let { test -> outcome?.let { guidedTest(test, it, layout, units) } },
    bulletins = bulletins(code, car),
    ownerReports = ownerReports(code, car),
    leaks = GarageLeakMaps.of(car).takeIf { playbook.namesVacuumLeak },
)

internal fun bulletins(code: DtcCode, car: CarDetails): List<CarBulletin> = variants(code, car) { it is Bulletin || it is FactoryManual }

internal fun ownerReports(code: DtcCode, car: CarDetails): List<CarBulletin> = variants(code, car) { it is OwnerReports }

private fun variants(code: DtcCode, car: CarDetails, kind: (VariantSource) -> Boolean): List<CarBulletin> =
    Playbooks.variantsFor(code, car).filter { kind(it.source) }.map { CarBulletin(it.finding, it.source.said) }

private fun guidedTest(test: LiveTest, outcome: TestRun, layout: OxygenSensorLayout, units: Units): GuidedTest =
    GuidedTest(test.named(layout), listOfNotNull(prepare(test.preparation, units)) + test.steps.map { step(it, units) }, outcome)

private fun prepare(preparation: Preparation, units: Units): TestStep? = when (preparation) {
    is Preparation.WarmEngine -> TestStep.WarmUp(coolant(preparation.coolantCelsius, units))
    is Preparation.DriveFirst -> TestStep.DriveFirst(preparation.minutes)
    Preparation.EngineRunning -> null
}

private fun LiveTest.named(layout: OxygenSensorLayout): String = when (this) {
    FuelTrims -> "fuel trims at idle and at a parked rpm hold"
    Catalyst -> "catalyst, from the front and rear oxygen sensors"
    Misfire -> "misfires, from the car's own misfire counts and the fuel trims at idle"
    Thermostat -> "thermostat, from the coolant temperature on a steady drive"
    IdleSpeed -> "idle speed, from the warm idle rpm and the fuel trims, parked with the A/C and headlights off"
    is OxygenSensorCheck -> "oxygen sensor bank $bank sensor $sensor, from its voltage on a steady hold or drive"
    is SensorReadingCheck -> "${sensor.pid.labelIn(layout)} sensor, from its live reading while parked, warm or cold"
}

private fun step(segment: Segment, units: Units): TestStep {
    val seconds = segment.holdFor.inWholeSeconds.toInt()
    val from = segment.rpm.start.toInt()
    val to = segment.rpm.endExclusive.toInt()
    return when (segment) {
        is Segment.Idle -> TestStep.Idle(to, seconds)
        is Segment.ParkedRev -> TestStep.ParkedRev(from, to, seconds)
        is Segment.Steady -> TestStep.Steady(from, to, seconds)
        is Segment.Cruise -> TestStep.Cruise(amount(Measure("speed", segment.atLeastKmh, LiveUnit.Speed), units), seconds)
    }
}

internal fun testRun(result: LiveTestResult, layout: OxygenSensorLayout, units: Units): TestRun = when (result) {
    is LiveTestResult.CannotRun -> TestRun.CannotRun(why(result.why, layout))
    is LiveTestResult.NotWarm -> TestRun.NotWarm(coolant(result.coolantCelsius, units), coolant(LiveTest.WARM_AT_LEAST_CELSIUS, units))
    is LiveTestResult.StepsMissing -> TestRun.StepsLeft(result.missing.map { step(it, units) })
    is LiveTestResult.Verdict -> TestRun.Verdict(result.findings.map { bank(it, units) })
}

private fun why(why: CannotRunWhy, layout: OxygenSensorLayout): String = when (why) {
    CannotRunWhy.NoAdapter -> "the adapter is not connected"
    CannotRunWhy.Starting -> "live data is still starting, so try again in a few seconds"
    is CannotRunWhy.CarSilent -> "the car is not answering live data requests (${silentReason(why.reason)}); the ignition may be off"
    CannotRunWhy.NothingSupported -> "this car reports none of the live values the app reads"
    is CannotRunWhy.NotSupported -> "this car does not report ${why.pids.joinToString { it.labelIn(layout) }}"
    CannotRunWhy.SensorLayoutUnknown -> "the car does not say where its oxygen sensors sit, so the app cannot tell a front sensor from a rear one"
    CannotRunWhy.NoOxygenSensorPair ->
        "this car does not report a front oxygen or wideband sensor together with a narrowband rear oxygen sensor on any bank"
    CannotRunWhy.NothingReadYet -> "no live values have been read yet, so try again in a few seconds"
    is CannotRunWhy.SensorNotNarrowband ->
        "this car does not report bank ${why.bank} sensor ${why.sensor} as a narrowband oxygen sensor. It may be a wideband sensor, " +
            "which this test does not read"
}

private fun bank(finding: BankFinding, units: Units) =
    BankVerdict(finding.bank, finding.finding.said, finding.measured.map { NamedAmount(it.name, amount(it, units)) })

private fun amount(measure: Measure, units: Units): Amount = measure.unit?.shownIn(units)
    ?.let { shown -> Amount(shown.of(measure.value), shown.symbol, shown.decimals, shown.signed) }
    ?: Amount(measure.value, "", 0)

private fun coolant(celsius: Double, units: Units): Amount = amount(Measure("coolant", celsius, LiveUnit.Temperature), units)
