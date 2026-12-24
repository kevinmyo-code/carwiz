package app.otto.cartools

import app.otto.garage.playbook.Playbooks
import app.otto.model.CarDetails
import app.otto.obd.DtcCode

data class CodeRepair(val causes: List<String>, val fix: String, val costLowUsd: Int, val costHighUsd: Int)

fun codeRepair(code: String, car: CarDetails): CodeRepair? =
    DtcCode.parse(code)?.let { Playbooks.forCar(it, car.make) }?.let { playbook ->
        CodeRepair(playbook.causes.map { it.text }, playbook.fix, playbook.cost.lowUsd, playbook.cost.highUsd)
    }
