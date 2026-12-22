package app.otto.garage

import app.otto.obd.LogTopic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class LogUploaderTest {
    private val pending = PendingLog(now = { Instant.parse("2026-12-21T09:30:00Z") })
    private val server = FakeLogUploads()
    private val helping = MutableStateFlow(true)
    private val shown = MutableStateFlow(true)
    private val notes = mutableListOf<String>()
    private var ids = 0
    private val crashFile = MemoryFile()
    private val uploader = LogUploader(pending, server, helping, shown, { _, message -> notes += message }, CrashKeeper(pending, crashFile), newId = { "batch-${++ids}" })

    private fun restarted() = LogUploader(pending, server, helping, shown, { _, message -> notes += message }, CrashKeeper(pending, crashFile), newId = { "batch-${++ids}" })

    private fun TestScope.running() {
        uploader.start(backgroundScope)
        runCurrent()
    }

    private fun TestScope.after(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    @Test
    fun whileTheAppIsOpenTheLinesGoUpEveryHalfHour() = runTest {
        running()
        pending.write(LogTopic.Ble, "adapter lost")

        after(29.minutes)
        assertEquals(emptyList(), server.sent)
        after(1.minutes)
        assertEquals(listOf(listOf("adapter lost")), server.sent.map { batch -> batch.lines.map { it.text } })

        pending.write(LogTopic.Ble, "adapter found")
        after(30.minutes)
        assertEquals(listOf("batch-1", "batch-2"), server.sent.map { it.id })
    }

    @Test
    fun aLineWrittenRightAfterTheStartGoesUpWithTheFirstBatch() = runTest {
        uploader.start(backgroundScope)
        pending.write(LogTopic.Ble, "background service started again by Android")

        after(30.minutes)

        assertEquals(listOf(listOf("background service started again by Android")), server.sent.map { batch -> batch.lines.map { it.text } })
    }

    @Test
    fun leavingTheAppSendsTheLinesOnceTenMinutesHavePassed() = runTest {
        running()
        pending.write(LogTopic.Elm, "> 0902")

        after(5.minutes)
        shown.value = false
        runCurrent()
        assertEquals(emptyList(), server.sent)
        after(5.minutes)
        assertEquals(1, server.sent.size)
    }

    @Test
    fun aFailedUploadSendsTheSameBatchAgainLaterAndNewLinesWaitForTheNext() = runTest {
        server.answers += LogSent.Failed("network: IOException")
        running()
        pending.write(LogTopic.Scan, "scan failed")

        after(30.minutes)
        pending.write(LogTopic.Scan, "scan done")
        after(15.seconds)

        assertEquals(listOf("batch-1", "batch-1"), server.sent.map { it.id })
        assertEquals(listOf("scan failed"), server.sent.last().lines.map { it.text })
        assertEquals(listOf("diagnostic log upload failed, retry in 15s: network: IOException"), notes)
        after(30.minutes)
        assertEquals(listOf("scan done"), server.sent.last().lines.map { it.text })
    }

    @Test
    fun aRefusedBatchIsDroppedAndSaidOnce() = runTest {
        server.answers += LogSent.Refused("http_429")
        running()
        pending.write(LogTopic.Live, "drive watch started")

        after(2.hours)

        assertEquals(listOf("batch-1"), server.sent.map { it.id })
        assertEquals(listOf("diagnostic log upload refused, not sent again: http_429"), notes)
    }

    @Test
    fun withHelpImproveOffNothingIsCollectedOrSent() = runTest {
        helping.value = false
        running()
        pending.write(LogTopic.Ble, "adapter lost")

        after(2.hours)

        assertEquals(emptyList(), server.sent)
    }

    @Test
    fun turningHelpImproveOffDropsABatchThatWasWaitingToBeSentAgain() = runTest {
        server.answers += LogSent.Failed("http_503")
        running()
        pending.write(LogTopic.Ble, "adapter lost")
        after(30.minutes)

        helping.value = false
        runCurrent()
        helping.value = true
        runCurrent()
        pending.write(LogTopic.Ble, "adapter found")
        after(30.minutes)

        assertEquals(listOf(listOf("adapter lost"), listOf("adapter found")), server.sent.map { batch -> batch.lines.map { it.text } })
    }

    @Test
    fun deletingForgetsUnsentLinesAndAsksTheServerToDeleteItsCopies() = runTest {
        server.answers += LogSent.Failed("http_503")
        running()
        pending.write(LogTopic.Ble, "adapter lost")
        after(30.minutes)
        pending.write(LogTopic.Ble, "adapter found")

        assertEquals(LogDelete.Done, uploader.deleteAll())
        after(2.hours)

        assertEquals(1, server.deletes)
        assertEquals(listOf("batch-1"), server.sent.map { it.id })
    }

    @Test
    fun aCrashKeepsTheRecentLinesWithItsTraceAndTheNextLaunchSendsThemAtOnce() = runTest {
        running()
        pending.write(LogTopic.Ble, "adapter lost")
        uploader.crashed(IllegalStateException("gatt closed"))

        restarted().start(backgroundScope)
        runCurrent()

        val batch = server.sent.single()
        assertEquals(listOf(LogTopic.Ble, LogTopic.Crash), batch.lines.map { it.topic }.distinct())
        assertEquals("adapter lost", batch.lines.first().text)
        assertTrue(batch.lines[1].text.endsWith("IllegalStateException: gatt closed"))
        assertEquals("", crashFile.text)
    }

    @Test
    fun aCrashThatFailsToSendStaysSavedForTheNextTry() = runTest {
        running()
        pending.write(LogTopic.Ble, "adapter lost")
        uploader.crashed(IllegalStateException("gatt closed"))
        server.answers += LogSent.Failed("network: IOException")

        restarted().start(backgroundScope)
        runCurrent()

        assertEquals(1, server.sent.size)
        assertEquals(server.sent.single().id, CrashKeeper(pending, crashFile).saved()?.id)
        after(15.seconds)
        assertEquals(2, server.sent.size)
        assertEquals("", crashFile.text)
    }

    @Test
    fun aSentCrashThatAFullPhoneCannotClearDoesNotStopTheUploads() = runTest {
        val crashed = uploader.start(backgroundScope)
        runCurrent()
        uploader.crashed(IllegalStateException("gatt closed"))
        crashed.cancel()
        crashFile.full = true

        restarted().start(backgroundScope)
        runCurrent()
        pending.write(LogTopic.Ble, "adapter found")
        after(30.minutes)

        assertEquals(listOf("batch-1", "batch-2"), server.sent.map { it.id })
        assertEquals(listOf("saved crash not cleared: IllegalStateException"), notes)
    }

    @Test
    fun linesOfADeleteAreNotSentUnderTheNextInstall() = runTest {
        running()
        pending.write(LogTopic.Ble, "before the delete")
        uploader.droppingUnsent { pending.write(LogTopic.Ble, "companion AA:BB:CC:DD:EE:FF let go") }
        pending.write(LogTopic.Ble, "after the delete")
        after(30.minutes)

        assertEquals(listOf("after the delete"), server.sent.flatMap { batch -> batch.lines.map { it.text } })
    }

    @Test
    fun withHelpImproveOffAFullPhoneStillStarts() = runTest {
        helping.value = false
        crashFile.full = true
        running()

        assertEquals(emptyList(), notes)
    }

    @Test
    fun withHelpImproveOffACrashIsNotKept() = runTest {
        helping.value = false
        running()
        uploader.crashed(IllegalStateException("gatt closed"))

        assertEquals(null, CrashKeeper(pending, crashFile).saved())
    }
}

private class FakeLogUploads : LogUploads {
    val sent = mutableListOf<LogBatch>()
    val answers = ArrayDeque<LogSent>()
    var deletes = 0

    override suspend fun upload(batch: LogBatch): LogSent {
        sent += batch
        return answers.removeFirstOrNull() ?: LogSent.Stored
    }

    override suspend fun deleteAll(): LogDelete {
        deletes++
        return LogDelete.Done
    }
}
