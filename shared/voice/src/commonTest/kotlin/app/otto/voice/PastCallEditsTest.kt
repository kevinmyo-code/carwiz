package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PastCallEditsTest {
    private class Disk : PastCallsFile, UnreadableCopy {
        var text: String? = null
        var full = false

        override suspend fun read(): String? = text

        override suspend fun write(text: String) {
            if (full) throw IllegalStateException("disk full")
            this.text = text
        }

        override suspend fun keep(text: String) = Unit

        override suspend fun keptAt(): Instant? = null

        override suspend fun drop() = Unit
    }

    private val disk = Disk()
    private val now = Instant.parse("2026-12-12T09:00:00Z")
    private val history = CallHistory(disk, disk, { now }, VoiceLog {})
    private val call = aCall(started = now - 1.hours)
    private var serverAnswer: ServerAnswer = ServerAnswer.Done
    private val serverDeletes = mutableListOf<Instant?>()
    private val server = object : TranscriptUploads {
        override suspend fun upload(call: PastCall) = ServerAnswer.Done

        override suspend fun rate(started: Instant, rating: CallRating.Told) = ServerAnswer.Done

        override suspend fun delete(started: Instant) = serverAnswer.also { serverDeletes += started }

        override suspend fun deleteAll() = serverAnswer.also { serverDeletes += null }
    }
    private val uploader = TranscriptUploader(history, server, MutableStateFlow(false), VoiceLog {})
    private val memoryFile = object : MemoryFile {
        var text: String? = null
        var full = false

        override suspend fun read(): String? = text

        override suspend fun write(text: String) {
            check(!full) { "disk full" }
            this.text = text
        }

        override suspend fun delete() {
            text = null
        }
    }
    private val book = MemoryBook(memoryFile, Disk(), { now }, VoiceLog {})

    private fun TestScope.memory() = StoredCallMemory(book, DistillJob(book, history, { _, _, _, _ -> error("these tests never distil") }, { true }, { true }, VoiceLog {}, RecordingDiagnoses()), { true }, MutableStateFlow(true), backgroundScope, VoiceLog {})

    private fun TestScope.edits() = PastCallEdits(history, PastCallDeletion(uploader, memory()), backgroundScope)

    private suspend fun TestScope.editsWithOneCall(kept: PastCall = call): PastCallEdits {
        val edits = edits()
        runCurrent()
        history.keep(kept)
        runCurrent()
        edits.toastGone(checkNotNull(edits.toast.value))
        return edits
    }

    @Test
    fun aSavedCallIsAToast() = runTest {
        val edits = edits()
        runCurrent()
        history.keep(call)
        runCurrent()
        assertEquals(PastCallsNotice.Saved, edits.toast.value?.notice)
    }

    @Test
    fun aCallThatCannotBeSavedIsAToast() = runTest {
        val edits = edits()
        runCurrent()
        disk.full = true
        history.keep(call)
        runCurrent()
        assertEquals(PastCallsNotice.NotSaved, edits.toast.value?.notice)
    }

    @Test
    fun aDeleteThatCannotBeWrittenSaysSoAndKeepsTheCall() = runTest {
        val edits = editsWithOneCall()
        disk.full = true
        edits.delete(call)
        runCurrent()
        assertEquals(PastCallsNotice.CallNotDeleted, edits.toast.value?.notice)
        assertEquals(PastCalls.Kept(listOf(call)), edits.calls.value)
    }

    @Test
    fun aDeleteAllThatCannotBeWrittenSaysSoAndKeepsTheCalls() = runTest {
        val edits = editsWithOneCall()
        disk.full = true
        edits.deleteAll()
        runCurrent()
        assertEquals(PastCallsNotice.CallsNotDeleted, edits.toast.value?.notice)
        assertEquals(PastCalls.Kept(listOf(call)), edits.calls.value)
    }

    @Test
    fun aDeleteThatWorksShowsNoToast() = runTest {
        val edits = editsWithOneCall()
        edits.delete(call)
        runCurrent()
        assertNull(edits.toast.value)
        assertEquals(PastCalls.Kept(emptyList()), edits.calls.value)
    }

    @Test
    fun theSameFailureTwiceIsTwoToasts() = runTest {
        val edits = editsWithOneCall()
        disk.full = true
        edits.delete(call)
        runCurrent()
        val first = checkNotNull(edits.toast.value)
        edits.delete(call)
        runCurrent()
        assertEquals(first.notice, edits.toast.value?.notice)
        assertNotEquals(first, edits.toast.value)
    }

    @Test
    fun anOlderToastGoingLeavesTheNewerOne() = runTest {
        val edits = editsWithOneCall()
        disk.full = true
        edits.delete(call)
        runCurrent()
        val older = checkNotNull(edits.toast.value)
        edits.deleteAll()
        runCurrent()
        edits.toastGone(older)
        assertEquals(PastCallsNotice.CallsNotDeleted, edits.toast.value?.notice)
    }

    @Test
    fun deletingAnUploadedCallWhileOfflineDeletesItOnThePhoneWithNoToast() = runTest {
        val sent = call.copy(training = TrainingCopy.Sent)
        val edits = editsWithOneCall(sent)
        serverAnswer = ServerAnswer.Failed("network")
        edits.delete(sent)
        runCurrent()
        assertNull(edits.toast.value)
        assertEquals(emptyList(), (edits.calls.value as PastCalls.Kept).calls)
        assertEquals(listOf<Instant?>(sent.started), serverDeletes)
    }

    @Test
    fun deletingACallThatWasNeverUploadedLeavesTheServerAlone() = runTest {
        val edits = editsWithOneCall()
        edits.delete(call)
        runCurrent()
        assertEquals(emptyList(), serverDeletes)
    }

    @Test
    fun deletingACallSkipsItsDistilFirst() = runTest {
        val talked = call.copy(lines = List(2) { PastLine.Said(TranscriptLine.Who.User, "It shakes", it.seconds) })
        val edits = editsWithOneCall(talked)
        book.track(talked)
        edits.delete(talked)
        runCurrent()
        assertEquals(DistillState.Skipped(MemoryStore.CALL_DELETED), book.kept()?.ledger?.get(talked.started))
        assertEquals(PastCalls.Kept(emptyList()), edits.calls.value)
    }

    @Test
    fun aCallWhoseMemoriesCannotBeForgottenIsStillDeletedAndSaysSo() = runTest {
        val talked = call.copy(lines = List(2) { PastLine.Said(TranscriptLine.Who.User, "It shakes", it.seconds) })
        val edits = editsWithOneCall(talked)
        book.track(talked)
        memoryFile.full = true
        edits.delete(talked)
        runCurrent()
        assertEquals(PastCallsNotice.CallNotesNotCleared, edits.toast.value?.notice)
        assertEquals(PastCalls.Kept(emptyList()), edits.calls.value)
    }

    @Test
    fun callsWhoseMemoriesCannotBeForgottenAreStillDeletedAndSaySo() = runTest {
        val talked = call.copy(lines = List(2) { PastLine.Said(TranscriptLine.Who.User, "It shakes", it.seconds) })
        val edits = editsWithOneCall(talked)
        book.track(talked)
        memoryFile.full = true
        edits.deleteAll()
        runCurrent()
        assertEquals(PastCallsNotice.CallsNotesNotCleared, edits.toast.value?.notice)
        assertEquals(PastCalls.Kept(emptyList()), edits.calls.value)
    }

    @Test
    fun deletingEveryCallSkipsEveryDistil() = runTest {
        val talked = call.copy(lines = List(2) { PastLine.Said(TranscriptLine.Who.User, "It shakes", it.seconds) })
        val edits = editsWithOneCall(talked)
        book.track(talked)
        edits.deleteAll()
        runCurrent()
        assertEquals(DistillState.Skipped(MemoryStore.CALL_DELETED), book.kept()?.ledger?.get(talked.started))
    }

    @Test
    fun aThumbsDownAsksWhyAndTheAnswerEndsTheAsk() = runTest {
        val rated = aCallWorthRating(started = now - 1.hours)
        val edits = editsWithOneCall(rated)
        backgroundScope.launch { edits.rateAsk.collect {} }
        runCurrent()
        val first = checkNotNull(edits.rateAsk.value)
        assertEquals(RateAsk(rated.started, RateQuestion.HowItWent), first)
        edits.rate(first, CallRating.Bad(BadCallWhy.NotAsked))
        runCurrent()
        val second = checkNotNull(edits.rateAsk.value)
        assertEquals(RateAsk(rated.started, RateQuestion.WhatWentWrong), second)
        edits.rate(second, CallRating.Bad(BadCallWhy.Misheard))
        runCurrent()
        assertNull(edits.rateAsk.value)
        assertNull(edits.toast.value)
    }

    @Test
    fun aRatingThatCannotBeWrittenSaysSoAndKeepsAsking() = runTest {
        val edits = editsWithOneCall(aCallWorthRating(started = now - 1.hours))
        backgroundScope.launch { edits.rateAsk.collect {} }
        runCurrent()
        val ask = checkNotNull(edits.rateAsk.value)
        disk.full = true
        edits.rate(ask, CallRating.Good)
        runCurrent()
        assertEquals(PastCallsNotice.RatingNotSaved, edits.toast.value?.notice)
        assertEquals(ask, edits.rateAsk.value)
    }
}
