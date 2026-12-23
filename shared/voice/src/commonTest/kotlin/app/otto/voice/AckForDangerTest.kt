package app.otto.voice

import app.otto.voice.AckSound.Gotcha
import app.otto.voice.AckSound.GotIt
import app.otto.voice.AckSound.Hmm
import app.otto.voice.AckSound.Mm
import app.otto.voice.AckSound.MmHm
import app.otto.voice.AckSound.Okay
import app.otto.voice.AckSound.Right
import app.otto.voice.AckSound.So
import app.otto.voice.AckSound.Uh
import app.otto.voice.AckSound.Um
import app.otto.voice.AckSound.Well
import kotlin.test.Test

class AckForDangerTest {
    @Test
    fun aNamedDangerIsNotedNotThoughtOver() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf(
            "There's smoke coming out of the hood, what do I do?",
            "It's overheating on the highway",
            "Um, I smell fumes in the cabin",
            "The oil pressure light came on and it won't start",
            "The brakes are grinding, how do I stop it?",
            "I smell fumes in here, tell me what to do",
            "I smell gas in the car",
            "I smell petrol in the cabin",
            "There's petrol leaking under the car",
            "I've got a petrol leak",
            "The cabin reeks of gas",
            "It stinks of petrol in here",
            "I think there's smoke coming from the hood",
            "So it's smoking again",
            "My brakes just went out",
            "It just started smoking",
            "There's just a lot of smoke",
            "The brakes barely work",
        ),
    )

    @Test
    fun aDangerThatEndsInAYesOrNoQuestionGetsNoOkay() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "It's overheating, is it safe to drive?",
            "There's smoke under the hood, should I pull over",
            "The brakes squeal; um, does that matter",
            "I smell fumes, so is it bad, man?",
            "The brakes are fine?",
            "It's smoking a little, that's normal, right?",
            "The coolant temp is high, isn't it?",
        ),
    )

    @Test
    fun aTurnThatSpeaksOfDrivingOnNeverGetsASoundLikeAYes() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "So I can keep driving it.",
            "It's overheating but I can still drive it.",
            "So it's safe.",
            "Then it's okay to take it on the highway",
            "I guess it's all right to wait",
            "I could just drive it home.",
            "Tow it or keep driving",
            "Can you check if it's safe?",
            "The brakes are good to go",
        ),
    )

    @Test
    fun aPlanToDriveOnNeverGetsASoundLikeAYes() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "I'm just gonna drive it home",
            "I'm gonna go ahead and drive it home",
            "Okay, why not just drive it home?",
            "I'll go on and drive it",
            "I'm taking it on the freeway",
            "I drive it like that",
            "Let my kid drive it",
            "It still drives",
            "I'm halfway home",
            "I just turned the light off and kept going",
            "I can't stop now",
            "I don't have time to pull over",
            "I'm gonna take it on the highway",
            "I'll take it easy and drive it home",
            "I think I can make it home",
            "I've been driving it like that for a week",
            "I have to drive to Denver tomorrow",
            "I'm just gonna keep going",
            "I just need to get home",
            "I'll limp it home",
            "I wanna drive it",
            "I'm gonna run it till Friday",
            "I'm taking it on a road trip tomorrow",
            "I'm not pulling over",
            "It's overheating but I'm almost home",
            "The oil light's on but it runs great",
        ),
    )

    @Test
    fun aPlanThatCouldBurnHimNeverGetsASoundLikeAYes() = assertAllGet(ClipKind.QuestionAck, said = listOf("I'm gonna open the radiator cap", "I'm about to take off the radiator cap"))

    @Test
    fun aPlanOrAShrugNeverGetsASoundLikeAYes() = assertAllHear(
        Hmm, Mm,
        said = listOf(
            "I'll look at it tomorrow",
            "I'll just top it off and go",
            "The battery light came on, gonna try to reach my sister's place",
            "We're heading up to the lake with it on Friday",
            "The belt squeals, but whatever",
            "It clunks when I turn, I've had worse though",
            "It's just the wheel shaking",
            "The pads are getting thin, I guess",
        ),
    )

    @Test
    fun aPlanToGetHelpOrDoAStepIsNoted() = assertAllHear(
        Okay, GotIt, MmHm, Gotcha, Right,
        said = listOf("I'll get that checked", "I'm taking it to the shop", "I'll let you know how it goes", "Okay, I'll look for that", "I just filled it up", "It was just a blown fuse"),
    )

    @Test
    fun aPlanThatHeGaveUpIsNoPlanToDriveOn() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf("I was gonna drive to work and it won't start"),
    )

    @Test
    fun aProblemThatHePlaysDownNeverGetsASoundLikeAYes() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "So it can wait",
            "It's probably nothing",
            "So I don't need to pull over",
            "I'm gonna ignore it for now",
            "So I'm good",
            "It'll be fine till Friday",
            "The shop said it's fine",
            "It's only a small leak",
            "It's not that bad",
            "It's just a noise",
            "Go ahead and tell me it's fine",
            "I'm not worried about it",
        ),
    )

    @Test
    fun aDangerThatHeCallsFineNeverGetsASoundLikeAYes() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "It's smoking, that's fine, right",
            "The brakes are grinding, but it's normal.",
            "It ran hot. The coolant temp is okay.",
            "The brakes are fine.",
            "The brakes look good to me.",
            "The brakes still work.",
            "The shop said the smoke is nothing.",
            "It only smokes a bit.",
            "It's just the brakes.",
            "I smell petrol but it drives fine",
            "It reeks of gas but it drives fine",
        ),
    )

    @Test
    fun aCarThatCannotBeDrivenIsNoTalkOfDrivingOn() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf("I can't drive it like this", "We still can't drive the van", "The shop said don't keep it running and you can't drive it"),
    )

    @Test
    fun wordsThatOnlySoundLikeDrivingOnAreNone() = assertAllHearSomethingOtherThan(
        So, Well, Um, Uh,
        said = listOf("I need to replace the drive belt", "I can't stop it from leaking", "I'm taking it to the shop", "It still runs rough", "It kept going down", "It's just a 2012 Accord", "Sounds good to me"),
    )

    @Test
    fun aQuestionAboutADangerGetsNoOkaySoItNeverSoundsLikeAYes() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf("Is smoke from the exhaust bad?", "So is it safe to drive?", "The engine is overheating. Can I drive it home?", "Tell me if the brakes are safe"),
    )
}
