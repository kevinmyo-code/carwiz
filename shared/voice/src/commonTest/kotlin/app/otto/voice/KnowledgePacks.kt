package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

val m3 = VehicleKey("BMW", "M3", 2011)

val m3Car = CarSnapshot.NotScanned("M3", CarSetup(CarDetails("BMW", "M3", 2011, null, null), odometer = null, gaps = emptyList()), id = CarId("M3"))

val airBagRecall = RecallCampaign(
    campaignNumber = "20V017000",
    component = "AIR BAGS:FRONTAL:DRIVER SIDE:INFLATOR MODULE",
    summary = "The driver's frontal air bag inflator may explode when the air bag deploys.",
    consequence = "An inflator explosion may result in sharp metal fragments striking the driver or other occupants resulting in serious injury or death.",
    remedy = "BMW will notify owners, and dealers will replace the driver air bag, free of charge.",
    reportedOn = LocalDate.parse("2020-01-15"),
    parkIt = false,
    parkOutside = false,
    overTheAir = false,
    filedUnder = listOf("M3"),
)

val m3Pack = KnowledgePack(
    filedUnder = listOf("M3"),
    readAt = Instant.parse("2026-12-10T09:30:00Z"),
    stale = false,
    recalls = listOf(airBagRecall),
    ownerReports = OwnerReports(
        total = 25,
        components = listOf(
            ComponentReports("ENGINE", complaints = 12, crashes = 0, fires = 1, injuries = 0, deaths = 0, newestFiledOn = LocalDate.parse("2023-09-05")),
            ComponentReports("AIR BAGS", complaints = 7, crashes = 2, fires = 0, injuries = 3, deaths = 0, newestFiledOn = LocalDate.parse("2021-04-02")),
        ),
    ),
)

val issuesNotLookedUp = "- Recalls and owner reports: not looked up in this test."
