package app.otto.cartools

import app.otto.garage.SavedGarage
import app.otto.garage.diagnosed
import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.voice.CallDiagnosis
import app.otto.voice.DiagnosisBook
import kotlin.time.Instant

class GarageDiagnosisBook(private val garage: SavedGarage) : DiagnosisBook {
    override suspend fun save(car: CarId, call: Instant, diagnosis: CallDiagnosis) {
        val codes = diagnosis.codes.map { checkNotNull(DtcCode.parse(it)) { "$it is not a trouble code" } }.toSet()
        garage.update { it.diagnosed(car, call, codes, diagnosis.kinds) }
    }
}
