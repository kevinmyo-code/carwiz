package app.otto.garage

import app.otto.obd.LivePid

enum class FuelBank(val number: Int, val shortTerm: LivePid, val longTerm: LivePid) {
    One(1, LivePid.ShortTermFuelTrimBank1, LivePid.LongTermFuelTrimBank1),
    Two(2, LivePid.ShortTermFuelTrimBank2, LivePid.LongTermFuelTrimBank2),
}
