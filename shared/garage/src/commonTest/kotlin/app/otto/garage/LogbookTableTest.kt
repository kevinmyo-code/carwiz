package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.EntrySource
import app.otto.model.Money
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class LogbookTableTest {
    private val utc = TimeZone.UTC
    private val code = DtcCode.parse("P0300")!!
    private val found = LogbookRow.CodesFound(Instant.parse("2026-09-28T12:00:00Z"), listOf(code), miles = null)
    private val clear = LogbookRow.Clear(CodeClear(Instant.parse("2026-10-02T12:00:00Z"), listOf(code), ClearEnd.Cleared, null))
    private val oil = service(LocalDate(2026, 5, 20))
    private val pads = service(LocalDate(2025, 3, 3))

    private fun service(day: LocalDate, cost: Long? = null) = LogbookRow.Service(
        ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(day), null, EntrySource.App, EntryDetails(cost = cost?.let(Money::ofCents))),
    )

    private fun rows(table: LogbookTable) = table.lines.filterIsInstance<LogbookLine.Row>().map { it.row }

    @Test
    fun theServiceFilterShowsServiceEntriesAndTheCodesFilterShowsCodesFoundAndCleared() {
        val log = listOf(clear, found, oil)
        assertEquals(log, rows(log.table(LogbookFilter.All, 2026, utc)))
        assertEquals(listOf(oil), rows(log.table(LogbookFilter.Service, 2026, utc)))
        assertEquals(listOf(clear, found), rows(log.table(LogbookFilter.Codes, 2026, utc)))
    }

    @Test
    fun theCostColumnShowsOnlyWhenAShownEntryHasACost() {
        assertEquals(false, listOf(found, oil).table(LogbookFilter.All, 2026, utc).showsCost)
        val log = listOf(found, service(LocalDate(2026, 5, 20), cost = 6_200))
        assertEquals(true, log.table(LogbookFilter.All, 2026, utc).showsCost)
        assertEquals(false, log.table(LogbookFilter.Codes, 2026, utc).showsCost)
    }

    @Test
    fun aLogbookWithinThisYearHasNoYearHeads() {
        assertEquals(listOf(found, oil).map(LogbookLine::Row), listOf(found, oil).table(LogbookFilter.All, 2026, utc).lines)
    }

    @Test
    fun aLogbookThatReachesAnotherYearHeadsEachYear() {
        assertEquals(
            listOf(LogbookLine.Year(2026), LogbookLine.Row(oil), LogbookLine.Year(2025), LogbookLine.Row(pads)),
            listOf(oil, pads).table(LogbookFilter.All, 2026, utc).lines,
        )
        assertEquals(listOf(LogbookLine.Year(2026), LogbookLine.Row(oil)), listOf(oil).table(LogbookFilter.All, 2027, utc).lines)
    }

    @Test
    fun aScanLateOnNewYearsEveIsInTheOldYearWhereThePhoneIs() {
        val lateScan = LogbookRow.CodesFound(Instant.parse("2027-01-01T04:00:00Z"), listOf(code), miles = null)
        assertEquals(LogbookLine.Year(2026), listOf(lateScan).table(LogbookFilter.All, 2027, TimeZone.of("America/Los_Angeles")).lines.first())
    }
}
