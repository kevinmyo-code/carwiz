package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import kotlinx.datetime.LocalDate

val oilInSeptember = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-09-01")), Miles(61_500), EntrySource.Call)

val tiresInNovember = ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.On(LocalDate.parse("2026-11-20")), null, EntrySource.App)

fun gtiLogged(vararg entries: ServiceEntry): CarSnapshot.Scanned =
    gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(log = entries.toList()))
