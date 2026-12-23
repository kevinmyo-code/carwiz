package app.otto.voice

import kotlin.test.Test

class AckForTroubleTest {
    @Test
    fun someoneHurtOrGoneGetsNoSound() = assertAllGet(
        said = listOf(
            "It was my dad's truck, he passed away in June",
            "My grandma died and left me the Buick",
            "My brother just passed",
            "I'm driving to the hospital",
            "It's the car we took to the funeral",
            "Somebody ran the light and my wife got hurt",
            "I'm hurt, the car rolled",
            "Two people were badly injured in the accident",
            "Can you check it? She's been hurt.",
            "He's died, so it's my car now",
            "I lost my dad last month",
            "We buried my dad on Friday",
            "It was my late husband's car",
            "My dad's gone now, so I got the truck",
            "My mom's in the ICU",
            "He had a heart attack last week",
            "My wife has cancer, so I drive her around a lot",
            "My dog died last week",
            "I burned my hand on the radiator",
            "I hurt my back changing the tire",
            "My finger is bleeding",
        ),
    )

    @Test
    fun aCrashThatJustHappenedGetsNoSound() = assertAllGet(
        said = listOf("I just crashed", "We just got in a wreck", "Somebody just ran into me", "A guy just hit me"),
    )

    @Test
    fun wordsThatOnlySoundLikeALossGetTheirUsualSound() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf("My brother passed me his old truck", "My son passed his test", "My husband's gone to get a jump", "I lost my dad's keys"),
    )

    @Test
    fun bleedingTheBrakesIsADangerWordAndNoInjury() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf("My buddy is bleeding the brakes", "I'm bleeding the brakes right now"),
    )

    @Test
    fun aCarThatDiedIsNoPersonWhoDied() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf("It died at a light", "My Grand Cherokee died on the highway", "My wife's car died last night"),
    )

    @Test
    fun badNewsAboutTheCarGetsSympathy() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf(
            "My car won't start this morning",
            "It died on me at a red light",
            "Well, the check engine light came back on",
            "Check engine light is on again",
            "Ugh, I'm so sick of this rattle",
            "Somebody rear-ended me last night",
            "No, it won\u2019t start",
            "It's just not starting",
            "The battery is dead",
            "It stalled twice today and keeps dying",
            "The van got towed",
            "I'm stuck at the mall",
            "A truck hit my door",
            "Someone stole the catalytic converter",
            "They broke into it on Friday",
            "I have a flat tire",
            "I think the engine blew up",
            "It blew a fuse again",
            "It failed inspection",
            "It won't turn over",
            "The engine is shot",
            "I hit a deer last night",
            "I got a flat",
            "I'm on the side of the road",
            "I locked my keys in the car",
            "I'm having a rough day",
            "Hey Otto, how's it going? My car won't start.",
            "My car won't start, Otto",
        ),
    )

    @Test
    fun aLightThatIsBackIsBadNews() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf("The light's back", "The light is back on", "The codes are back", "Check engine light came on again"),
    )

    @Test
    fun somethingElseThatCameBackOnIsNoBadNews() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf(
            "The AC came back on",
            "I turned it off and on again",
            "I cleared it and it didn't come back on",
            "The light never came back on",
            "The codes came back clean",
            "The adapter light came back on",
        ),
    )

    @Test
    fun beingHitByNobodyIsNoBadNews() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf("Hit me with it", "Okay, hit me", "I hit my turn signal and it clicks fast", "It hit my budget hard"),
    )

    @Test
    fun aComplaintAboutOttoGetsNoSympathySound() = assertAllGet(ClipKind.Ack, ClipKind.NotedAck, said = listOf("You suck at this", "I hate your voice today", "This Otto thing is so annoying"))

    @Test
    fun badNewsThatNeverHappenedIsNoBadNews() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf(
            "It's never been in an accident",
            "The van hasn't died since Tuesday",
            "The thermostat is stuck open",
            "The battery isn't dead",
            "That fuse is not blown",
            "The rattle died down",
            "The report shows no accident",
            "It started, so I'm not stranded",
        ),
    )

    @Test
    fun aTroubleThatHeFixedGetsNoSympathy() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf(
            "I replaced the dead battery on Sunday",
            "My neighbor fixed the flat tire",
            "I swapped out that blown fuse",
            "I fixed it, it was a blown fuse",
            "Turns out it was just a dead battery",
            "I had a flat tire but I fixed it",
            "I got the flat tire fixed",
            "It wouldn't start but now it does",
            "It wouldn't start but I got it going",
            "I had a dead battery last week but it's good now",
        ),
    )

    @Test
    fun aPartThatHeReplacedAndThatStillFailsIsBadNews() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf(
            "I replaced the battery and it still won't start",
            "I changed the fuse and then it blew up",
            "I fixed it and it died again",
            "It died and they never fixed it",
            "It's not dead, it just won't start",
        ),
    )

    @Test
    fun swearingAloneIsNoBadNews() = assertAllGet(ClipKind.Ack, ClipKind.NotedAck, said = listOf("Damn, that was quick", "Holy crap, this thing is smart"))
}
