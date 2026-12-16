package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.TimeMark
import kotlinx.coroutines.delay

internal class IntroCall(private val book: IntroBook, private val answerer: Answerer, private val timer: TurnTimer) {
    suspend fun due(): Boolean = tried(IntroStep.Read, otherwise = false) { book.due() }

    suspend fun heard(intro: OttoLine, from: TimeMark) {
        delay(-from.elapsedNow())
        answerer.said(intro.words)
        tried(IntroStep.Save, otherwise = Unit) {
            book.introduced()
            timer.introduced()
        }
    }

    private suspend fun <T> tried(step: IntroStep, otherwise: T, work: suspend () -> T): T = try {
        work()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failed: Exception) {
        timer.introductionFailed(step, failed)
        otherwise
    }
}
