package app.otto.garage

import app.otto.garage.playbook.squeezed
import app.otto.model.CarDetails
import app.otto.model.Vin
import app.otto.obd.Reading
import kotlin.math.abs

internal enum class VinFit { Fits, Unsure, Clashes }

private const val YEARS_MISTOLD = 1

private val makesUsedForEachOther = listOf(
    setOf("CHEVROLET", "CHEVY"),
    setOf("VOLKSWAGEN", "VW"),
    setOf("DODGE", "RAM"),
    setOf("BMW", "MINI"),
    setOf("TOYOTA", "SCION"),
    setOf("NISSAN", "DATSUN"),
    setOf("HYUNDAI", "GENESIS"),
    setOf("LANDROVER", "RANGEROVER"),
)

private val modelsUsedForEachOther = listOf(setOf("MX5", "MIATA"), setOf("LANCER", "EVO"))

private val modelFamilyWords = setOf("SERIES", "CLASS")

internal fun SavedCar.fitOf(read: VinDecode?): VinFit {
    val details = read?.details
    return when {
        details != null && told.clashesWith(details) -> VinFit.Clashes
        details != null && told.isLike(details) && told.year != null && details.year != null -> VinFit.Fits
        hasGivenNoVin -> VinFit.Unsure
        else -> VinFit.Fits
    }
}

private val SavedCar.mayNotFitAVin: Boolean
    get() = vin == null && (hasGivenNoVin || told.make != null || told.model != null || told.year != null)

internal val SavedCar.holdsAnotherCarsVin: Boolean
    get() = vinSource == VinSource.Car && decode?.details?.let { makesClash(told.make, it.make) } == true

val SavedCar.ownDecode: VinDecode.Decoded? get() = (decode as? VinDecode.Decoded)?.takeUnless { holdsAnotherCarsVin }

internal fun SavedCar.takes(vin: Vin, read: VinDecode?): Boolean = this.vin == vin || !mayNotFitAVin || fitOf(read) == VinFit.Fits

internal fun List<SavedCar>.onlyOneLike(read: CarDetails?): SavedCar? =
    read?.let { details -> singleOrNull { it.vin == null && it.told.isLike(details) } }

internal fun SavedCar.trusting(read: CarDetails): SavedCar = copy(
    told = told.copy(
        make = told.make.takeUnless { makesClash(it, read.make) },
        model = told.model.takeUnless { makesClash(told.make, read.make) || modelsClash(it, read.model) },
        year = told.year.takeUnless { yearsClash(it, read.year) },
    ),
)

internal fun SavedCar.withoutReadsOf(vin: Vin): SavedCar =
    withVin(null).copy(scans = scans.filterNot { it.vin == vin }, odometers = odometers.replacing(car = null).withoutDistances())

private val SavedCar.hasGivenNoVin: Boolean get() = scans.any { it.reads.vin == Reading.NotRead.NoData }

private fun CarDetails.clashesWith(read: CarDetails): Boolean =
    makesClash(make, read.make) || modelsClash(model, read.model) || yearsClash(year, read.year)

private fun CarDetails.isLike(read: CarDetails): Boolean =
    make != null && read.make != null && model != null && read.model != null && !clashesWith(read)

private fun yearsClash(told: Int?, read: Int?): Boolean = told != null && read != null && abs(told - read) > YEARS_MISTOLD

private fun makesClash(told: String?, read: String?): Boolean =
    told != null && read != null && !namesOverlap(told, read, makesUsedForEachOther)

private fun modelsClash(told: String?, read: String?): Boolean =
    told != null && read != null && !namesOverlap(told, read, modelsUsedForEachOther) && !isFamilyOf(told, read)

private fun namesOverlap(told: String, read: String, usedForEachOther: List<Set<String>>): Boolean {
    val one = told.squeezed()
    val other = read.squeezed()
    return one in other || other in one || usedForEachOther.any { names -> names.any { it in one } && names.any { it in other } }
}

private fun isFamilyOf(told: String, read: String): Boolean {
    val family = told.squeezed()
    return modelFamilyWords.any { it in family } && family.first() == read.squeezed().firstOrNull()
}
