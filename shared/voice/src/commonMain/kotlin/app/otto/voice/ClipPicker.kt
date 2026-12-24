package app.otto.voice

import kotlin.random.Random

class ClipPicker(private val library: ClipLibrary, val random: Random) {
    private val recent = mutableMapOf<ClipKind, ArrayDeque<OttoLine>>()
    private val quickSounds = QuickSounds(library, random)

    fun greeting(opening: Opening): Greeting {
        val followUps = SpokenGreetings.followUps(opening)
        val followUpComing = followUps.isNotEmpty()
        val recorded = library.variants(ClipKind.Pickup).filter { !followUpComing || !SpokenGreetings.asks(it.words) }.map(OttoLine::Recorded)
        val pickup = pick(ClipKind.Pickup, recorded.ifEmpty { SpokenGreetings.pickups(followUpComing).map { OttoLine.Spoken(it, Tone.Relaxed) } })
        return Greeting(pickup, followUps.randomOrNull(random))
    }

    fun introduction(opening: Opening): Greeting {
        val intro = library.variants(ClipKind.Intro).firstOrNull()?.let(OttoLine::Recorded) ?: OttoLine.Spoken(SpokenGreetings.INTRODUCTION, Tone.Relaxed)
        return Greeting(intro, SpokenGreetings.followUps(opening).randomOrNull(random))
    }

    fun ring(): Ring = library.variants(ClipKind.Ring).firstOrNull()?.let(Ring::Recorded) ?: Ring.Tone

    fun stillThere(): OttoLine = OttoLine.Recorded(next(ClipKind.StillThere))

    fun goodbye(goodbye: Goodbye): List<OttoLine> = when (goodbye) {
        Goodbye.DailyLimit -> listOf(OttoLine.Recorded(next(ClipKind.LimitReached)))
        Goodbye.Idle -> listOf(OttoLine.Recorded(next(ClipKind.IdleGoodbye)))
        Goodbye.LongCall -> listOf(OttoLine.Recorded(next(ClipKind.WrapUp)))
        is Goodbye.OutOfMinutes -> listOfNotNull(OttoLine.Recorded(next(ClipKind.OutOfMinutes)), goodbye.resetsAt?.let(::resetTime))
        Goodbye.OutOfMonth -> listOf(OttoLine.Recorded(next(ClipKind.OutOfMonth)))
        Goodbye.CannotTalk -> listOf(OttoLine.Recorded(next(ClipKind.CannotTalk)))
    }

    private fun resetTime(hour: ResetHour): OttoLine? = library.variants(ClipKind.ResetTime).firstOrNull { it.words == hour.words }?.let(OttoLine::Recorded)

    internal fun quickSound(sounds: List<AckSound>, said: String): QuickSound? = quickSounds.next(sounds, said)

    fun next(kind: ClipKind): Clip {
        val variants = library.variants(kind).map(OttoLine::Recorded)
        check(variants.isNotEmpty()) { "no recorded $kind clip" }
        return pick(kind, variants).clip
    }

    private fun <T : OttoLine> pick(kind: ClipKind, variants: List<T>): T {
        val played = recent.getOrPut(kind) { ArrayDeque() }
        val fresh = variants.filter { it !in played }.ifEmpty { variants }
        val picked = fresh[random.nextInt(fresh.size)]
        played.addLast(picked)
        while (played.size > maxOf(1, variants.size / 2)) played.removeFirst()
        return picked
    }
}
