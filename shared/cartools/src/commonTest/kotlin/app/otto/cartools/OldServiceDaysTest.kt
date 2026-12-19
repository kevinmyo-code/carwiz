package app.otto.cartools

import app.otto.garage.GarageStore
import app.otto.garage.TextFile
import app.otto.model.Units
import app.otto.voice.AdapterSeen
import app.otto.voice.OttoBrief
import app.otto.voice.Recall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class OldServiceDaysTest {
    private val nineAtNightInCalifornia = Instant.parse("2026-12-11T05:00:00Z")
    private val fileFromBeforeDaysWereWrittenAsDays = object : TextFile {
        override suspend fun read() = """{"cars":[{"id":"civic","name":"Civic","maintenance":{"entries":[{"item":"OilChange","source":"Call","doneOn":1788220800000,"miles":61500},{"item":"BrakePads","source":"Call","doneOn":1767139200000},{"item":"TireRotation","source":"App","monthsAgo":4,"toldAt":1796965200000}]}}],"selected":"civic"}"""

        override suspend fun write(text: String) = error("This test only reads.")
    }

    private suspend fun logLine(zone: TimeZone): String {
        val garage = GarageStore(fileFromBeforeDaysWereWrittenAsDays, setAside = {}).load().garage
        val car = carSnapshot(garage, nineAtNightInCalifornia, Units.UsCustomary)
        return OttoBrief.facts(car, AdapterSeen.Never, "", Recall.Off, Units.UsCustomary, zone)
            .lines().single { it.startsWith("- Maintenance log") }
    }

    @Test
    fun anOldFilesGivenDaysStayTheSameDayOnEitherSideOfTheDateLine() = runTest {
        assertEquals(
            "- Maintenance log, newest first, each with its entry number: #1 oil change on 2026-09-01, at 61500 miles; #3 tire rotation about 4 months before 2026-12-10; " +
                "#2 brake pad replacement on 2025-12-31.",
            logLine(TimeZone.of("America/Los_Angeles")),
        )
        assertEquals(
            "- Maintenance log, newest first, each with its entry number: #1 oil change on 2026-09-01, at 61500 miles; #3 tire rotation about 4 months before 2026-12-11; " +
                "#2 brake pad replacement on 2025-12-31.",
            logLine(TimeZone.of("Pacific/Auckland")),
        )
    }
}
