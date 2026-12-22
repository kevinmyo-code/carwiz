package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeSpeechToText(
    private val clock: TestClock,
    private val heard: List<String> = listOf("Any codes on my car?"),
    private val warmUpMs: List<Long> = listOf(500),
    private val finalTextMs: List<Long> = listOf(200),
    private val interims: List<String> = emptyList(),
    private val warmUpRefusal: Exception? = null,
    private val turnRefusal: Exception? = null,
    private val refusedFromTurn: Int = 0,
    private val interimAfterEndMs: Long? = null,
    private val wordsAfterEnd: List<Pair<Long, String>> = emptyList(),
) : SpeechToText {
    val sent = mutableListOf<AudioWindow>()
    val sentPerTurn = mutableListOf<List<AudioWindow>>()
    override val heardSoFar = MutableSharedFlow<String>(extraBufferCapacity = INTERIMS_HELD)
    var closes = 0
        private set
    var flushes = 0
        private set
    var moreHeard = 0
        private set
    var listeningFor: () -> ExpectedWords = { ExpectedWords.None }
        private set
    private var turns = 0
    private var warmUps = 0
    var readyAtMs: Long? = null
        private set

    override fun listenFor(words: () -> ExpectedWords) {
        listeningFor = words
    }

    override suspend fun warmUp() {
        delay(warmUpMs[warmUps++ % warmUpMs.size])
        warmUpRefusal?.let { throw it }
        readyAtMs = clock.nowMs
    }

    override suspend fun awaitSetUp() = Unit

    override fun flushHeard() {
        flushes++
    }

    override fun heardMore() {
        moreHeard++
    }

    override fun send(window: AudioWindow) {
        sent += window
        if (interims.isNotEmpty()) heardSoFar.tryEmit(interims[turns % interims.size])
    }

    override suspend fun finishTurn(soFar: (String) -> Unit, steps: (SpeechToTextStep) -> Unit): String {
        sentPerTurn += sent.drop(sentPerTurn.sumOf { it.size })
        val turn = turns++
        val finalMs = finalTextMs[turn % finalTextMs.size]
        val afterEnd = wordsAfterEnd.map { (atMs, words) -> atMs to { soFar(words) } } +
            listOfNotNull(interimAfterEndMs?.let { atMs -> atMs to { steps(SpeechToTextStep.Interim(1)) } })
        var atMs = 0L
        for ((stepMs, step) in afterEnd.filter { it.first < finalMs }.sortedBy { it.first }) {
            delay(stepMs - atMs)
            atMs = stepMs
            step()
        }
        delay(finalMs - atMs)
        if (turn >= refusedFromTurn) turnRefusal?.let { throw it }
        return heard[turn % heard.size].also { steps(SpeechToTextStep.Final(it.length)) }
    }

    override fun close() {
        closes++
    }

    private companion object {
        const val INTERIMS_HELD = 64
    }
}
