package app.otto.garage

import app.otto.model.BodyStyle
import app.otto.model.Build
import app.otto.model.Cab
import app.otto.model.CarDetails
import app.otto.model.DecodeWarning
import app.otto.model.Drive
import app.otto.model.Engine
import app.otto.model.EngineForm
import app.otto.model.Fuel
import app.otto.model.Gearbox
import app.otto.model.Induction
import app.otto.model.Plant
import app.otto.model.Transmission
import app.otto.model.Vin
import kotlin.math.roundToInt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

const val VPIC_DECODE_URL = "https://vpic.nhtsa.dot.gov/api/vehicles/DecodeVinValues/"

private val OK = 200..299

private val warningByErrorCode = mapOf(
    "1" to DecodeWarning.CheckDigitWrong,
    "11" to DecodeWarning.ModelYearWrong,
)

private const val VIN_DOES_NOT_FIT_THE_MAKERS_PATTERNS = "5"
private const val NO_DATA_FOR_THIS_VIN = "8"

private val errorCodesThatVouchOnlyForTheMake = setOf(VIN_DOES_NOT_FIT_THE_MAKERS_PATTERNS, NO_DATA_FOR_THIS_VIN)

private val fuelByElectrification = mapOf(
    "BEV" to Fuel.Electric,
    "FCEV" to Fuel.Hydrogen,
    "PHEV" to Fuel.PlugInHybrid,
    "HEV" to Fuel.Hybrid,
    "Mild" to Fuel.Hybrid,
    "Strong" to Fuel.Hybrid,
)

private val electricOnly = setOf("BEV", "FCEV")

private val fuelByPrimary = mapOf(
    "Gasoline" to Fuel.Gasoline,
    "Diesel" to Fuel.Diesel,
    "Electric" to Fuel.Electric,
    "Flexible Fuel Vehicle (FFV)" to Fuel.FlexFuel,
    "Ethanol (E85)" to Fuel.FlexFuel,
    "Methanol (M85)" to Fuel.FlexFuel,
    "Compressed Natural Gas (CNG)" to Fuel.NaturalGas,
    "Liquefied Natural Gas (LNG)" to Fuel.NaturalGas,
    "Natural Gas" to Fuel.NaturalGas,
    "Liquefied Petroleum Gas (propane or LPG)" to Fuel.Propane,
    "Compressed Hydrogen/Hydrogen" to Fuel.Hydrogen,
    "Fuel Cell" to Fuel.Hydrogen,
)

private val bodyByClass = mapOf(
    "Sedan/Saloon" to BodyStyle.Sedan,
    "Coupe" to BodyStyle.Coupe,
    "Convertible/Cabriolet" to BodyStyle.Convertible,
    "Cabriolet/Convertible" to BodyStyle.Convertible,
    "Roadster" to BodyStyle.Roadster,
    "Hatchback/Liftback/Notchback" to BodyStyle.Hatchback,
    "Wagon" to BodyStyle.Wagon,
    "Sport Utility Vehicle (SUV)/Multi-Purpose Vehicle (MPV)" to BodyStyle.Suv,
    "Sport Utility Vehicle [SUV]/Multipurpose Vehicle [MPV]" to BodyStyle.Suv,
    "Crossover Utility Vehicle (CUV)" to BodyStyle.Crossover,
    "Crossover Utility Vehicle [CUV]" to BodyStyle.Crossover,
    "Minivan" to BodyStyle.Minivan,
    "Van" to BodyStyle.Van,
    "Cargo Van" to BodyStyle.Van,
    "Pickup" to BodyStyle.Pickup,
)

private val driveByType = mapOf(
    "FWD/Front-Wheel Drive" to Drive.FrontWheel,
    "RWD/Rear-Wheel Drive" to Drive.RearWheel,
    "AWD/All-Wheel Drive" to Drive.AllWheel,
    "4WD/4-Wheel Drive/4x4" to Drive.FourWheel,
)

private val gearboxByStyle = mapOf(
    "Automatic" to Gearbox.Automatic,
    "Manual/Standard" to Gearbox.Manual,
    "Continuously Variable Transmission (CVT)" to Gearbox.Cvt,
    "Electronic Continuously Variable (e-CVT)" to Gearbox.Cvt,
    "Dual-Clutch Transmission (DCT)" to Gearbox.DualClutch,
    "Automated Manual Transmission (AMT)" to Gearbox.AutomatedManual,
)

private val cabByType = mapOf(
    "Regular" to Cab.Regular,
    "Extra/Super/Quad/Double/King/Extended" to Cab.Extended,
    "Crew/Super Crew/Crew Max" to Cab.Crew,
    "Mega" to Cab.Mega,
)

private val formByConfiguration = mapOf(
    "V-Shaped" to EngineForm.V,
    "Horizontally Opposed (boxer)" to EngineForm.Flat,
)

fun vpicDecodeUrl(vin: Vin, base: String = VPIC_DECODE_URL): String = "$base${vin.value}?format=json"

fun vpicAnswer(status: Int, body: String): VinDecode = if (status in OK) vpicDecode(body) else VinDecode.Failed(LookupProblem.BadAnswer)

private fun vpicDecode(body: String): VinDecode {
    val result = try {
        Json.parseToJsonElement(body).jsonObject["Results"]?.jsonArray?.singleOrNull()?.jsonObject
    } catch (_: IllegalArgumentException) {
        null
    } ?: return VinDecode.Failed(LookupProblem.BadAnswer)
    val errorCodes = result.field("ErrorCode").orEmpty().split(',').map(String::trim)
    val make = result.field("Make")?.let(::vpicMake)
    val details = if (errorCodes.any(errorCodesThatVouchOnlyForTheMake::contains)) CarDetails(make, null, null, null, null) else result.details(make)
    if (details.make == null && details.model == null && details.year == null) return VinDecode.UnknownVin
    return VinDecode.Decoded(details, errorCodes.mapNotNull(warningByErrorCode::get).toSet())
}

private fun JsonObject.details(make: String?): CarDetails {
    val electrification = field("ElectrificationLevel")?.substringBefore(' ')
    return CarDetails(
        make = make,
        model = field("Model"),
        year = field("ModelYear")?.toIntOrNull(),
        engine = engine(electrification),
        fuel = electrification?.let(fuelByElectrification::get) ?: field("FuelTypePrimary")?.let(fuelByPrimary::get),
        build = build(electrification),
    )
}

private fun JsonObject.field(name: String): String? =
    (get(name) as? JsonPrimitive)?.contentOrNull?.trim()?.takeUnless { it.isEmpty() || it == "Not Applicable" }

private fun JsonObject.engine(electrification: String?): Engine? {
    if (electrification in electricOnly) return Engine.ElectricMotor
    val displacement = field("DisplacementL")?.toDoubleOrNull()?.takeIf { it > 0 } ?: return null
    return Engine.Combustion((displacement * 10).roundToInt() / 10.0, field("EngineCylinders")?.toIntOrNull(), field("EngineModel"), induction())
}

private fun JsonObject.induction(): Induction? {
    val turbo = field("Turbo") == "Yes"
    val supercharged = field("OtherEngineInfo")?.contains("supercharg", ignoreCase = true) == true
    return Induction.of(turbo, supercharged)
}

private fun JsonObject.build(electrification: String?) = Build(
    trim = field("Trim"),
    series = field("Series"),
    body = field("BodyClass")?.let(bodyByClass::get),
    drive = field("DriveType")?.let(driveByType::get),
    transmission = field("TransmissionStyle")?.let(gearboxByStyle::get)?.let { Transmission(it, field("TransmissionSpeeds")?.toIntOrNull()) },
    plant = plant(),
    horsepower = if (electrification == null) horsepower() else null,
    cab = field("BodyCabType")?.let(cabByType::get),
    engineForm = field("EngineConfiguration")?.let(formByConfiguration::get),
)

private fun JsonObject.plant(): Plant? {
    val (city, state, country) = listOf("PlantCity", "PlantState", "PlantCountry").map { field(it)?.let(::vpicPlace) }
    return if (city == null && state == null && country == null) null else Plant(city, state, country)
}

private fun JsonObject.horsepower(): Int? {
    val from = field("EngineHP")?.toDoubleOrNull()?.roundToInt()?.takeIf { it > 0 } ?: return null
    val to = field("EngineHP_to")?.toDoubleOrNull()?.roundToInt() ?: from
    return from.takeIf { it == to }
}
