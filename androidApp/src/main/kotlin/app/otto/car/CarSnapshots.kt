package app.otto.car

import app.otto.garage.Garage
import app.otto.garage.activeCodes
import app.otto.obd.CarScan
import app.otto.obd.CodeMeaning
import app.otto.obd.Reading
import app.otto.obd.SaeCodeMeanings
import app.otto.voice.CarCode
import app.otto.voice.CarSnapshot

fun carSnapshot(garage: Garage?): CarSnapshot {
    val car = garage?.selected?.let(garage::car) ?: return CarSnapshot.NoCar
    val latest = car.scans.lastOrNull() ?: return CarSnapshot.NotScanned(car.name)
    return CarSnapshot.Scanned(
        car = car.name,
        at = latest.at,
        codes = latest.reads.activeCodes().map { CarCode(it.code.value, meaning(SaeCodeMeanings.of(it.code))) },
        notRead = latest.reads.notRead(),
    )
}

private fun meaning(meaning: CodeMeaning): String = when (meaning) {
    is CodeMeaning.Known -> meaning.text
    CodeMeaning.Unknown -> "Meaning not known"
}

private fun CarScan.notRead(): List<String> = listOf(
    "VIN" to vin,
    "stored codes" to stored,
    "pending codes" to pending,
    "permanent codes" to permanent,
    "readiness monitors" to readiness,
).filter { (_, reading) -> reading is Reading.NotRead }.map { (name, _) -> name }
