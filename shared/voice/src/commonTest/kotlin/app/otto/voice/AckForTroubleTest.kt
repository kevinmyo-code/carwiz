package app.otto.voice

import app.otto.voice.AckSound.Hmm
import app.otto.voice.AckSound.Mm
import app.otto.voice.AckSound.OhMan
import app.otto.voice.AckSound.Okay
import app.otto.voice.AckSound.Right
import app.otto.voice.AckSound.Ugh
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
            "I burned myself on the exhaust",
            "He passed a year ago",
            "She passed on last spring",
        ),
    )

    @Test
    fun aCrashThatJustHappenedGetsNoSound() = assertAllGet(
        said = listOf("I just crashed", "We just got in a wreck", "Somebody just ran into me", "A guy just hit me", "I just rolled my truck", "We just flipped over"),
    )

    @Test
    fun wordsThatOnlySoundLikeALossGetTheirUsualSound() = assertAllHearSomethingOtherThan(
        OhMan, Ugh,
        said = listOf(
            "My brother passed me his old truck",
            "My son passed his test",
            "He passed on the truck so I bought it",
            "My husband's gone to get a jump",
            "My wife's gone through three batteries",
            "My kid's dying to drive it",
            "I lost my dad's keys",
        ),
    )

    @Test
    fun wordsThatOnlySoundLikeAnInjuryGetTheirUsualSound() {
        assertAllGet(ClipKind.QuestionAck, said = listOf("Did I hurt my transmission?", "Is it gonna hurt my engine?"))
        assertAllHearSomethingOtherThan(
            OhMan, Ugh,
            said = listOf(
                "I just rolled over a hundred thousand miles",
                "I just flipped the breaker",
                "It just hit me that I never checked the oil",
                "I broke my control arm",
            ),
        )
    }

    @Test
    fun bleedingTheBrakesIsADangerWordAndNoInjury() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf("My buddy is bleeding the brakes", "I'm bleeding the brakes right now"),
    )

    @Test
    fun aCarThatDiedIsNoPersonWhoDied() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf(
            "It died at a light",
            "My Grand Cherokee died on the highway",
            "My wife's car died last night",
            "She died on me at the light",
            "He died at the light and I had to push him",
            "She died and now she won't start",
        ),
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
            "I have a flat tyre",
            "I blew a tyre",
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
    fun aProblemWithNoRuleOfItsOwnNeverGetsAYes() = assertAllHear(
        Hmm, Okay, Mm, Right,
        said = listOf(
            "My check engine light just came on",
            "The car shakes at idle",
            "The window is stuck",
            "My key won't turn",
            "It smells like syrup",
            "It's making a whining noise",
            "They charged me nine hundred bucks for it",
            "The heater quit on Monday",
        ),
    )

    @Test
    fun aUserWhoIsLostForAnAnswerHasAProblemNotJustANo() = assertAllHear(
        Hmm, Okay, Mm, Right,
        said = listOf("No, I don't know what that is", "I can't figure out why it does that", "No idea what that means", "Not yet, I'm not sure where to look"),
    )

    @Test
    fun aLightThatIsBackIsBadNews() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf("The light's back", "The light is back on", "The codes are back", "Check engine light came on again"),
    )

    @Test
    fun somethingElseThatCameBackOnIsNoBadNews() = assertAllHearSomethingOtherThan(
        OhMan, Ugh,
        said = listOf(
            "The AC came back on",
            "I turned it off and on again",
            "I cleared it and it didn't come back on",
            "The light never came back on",
            "The codes came back clean",
            "The adapter light came back on",
            "The lights are back to normal",
            "The light went back off",
            "The codes went back to zero",
            "The code came back as a misfire",
            "The dash lights came back on when I jumped it",
        ),
    )

    @Test
    fun beingHitByNobodyIsNoBadNews() = assertAllHearSomethingOtherThan(
        OhMan, Ugh,
        said = listOf("Hit me with it", "Okay, hit me", "I hit my turn signal and it clicks fast", "It hit my budget hard"),
    )

    @Test
    fun badNewsThatNeverHappenedIsNoBadNews() = assertAllHearSomethingOtherThan(
        OhMan, Ugh,
        said = listOf(
            "It's never been in an accident",
            "The van hasn't died since Tuesday",
            "The thermostat is stuck open",
            "The battery isn't dead",
            "That fuse is not blown",
            "The rattle died down",
            "The report shows no accident",
            "It started, so I'm not stranded",
            "None of the fuses are blown",
            "The fuse doesn't look blown",
            "I checked for a blown fuse",
            "Nobody hit me",
            "I'm not sick of it yet",
        ),
    )

    @Test
    fun aTroubleThatHeSaysHeDoesNotSeeIsANo() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf("I don't have a flat tire", "I don't have a flat tyre", "I don't see any blown fuses", "I don't think it's dead", "No codes came back"),
    )

    @Test
    fun aNotReachesOnlyToTheEndOfItsClause() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf(
            "Nothing, it won't start",
            "No clicking, it just won't start",
            "It's not the battery but it won't start",
            "I'm not sure why it died",
            "I have no idea why it won't start",
            "I can't believe it died",
            "My car won't start it just clicks",
            "nothing happens it won't start",
        ),
    )

    @Test
    fun aTroubleWordInAnotherSenseIsNoBadNews() = assertAllHearSomethingOtherThan(
        OhMan, Ugh,
        said = listOf(
            "The noise doesn't start until I hit fifty",
            "I'm not starting it yet",
            "It clunks when I hit a pothole",
            "I hit the car wash yesterday",
            "It happens at a dead stop",
            "It's dead quiet",
            "It sucks air through the hose",
            "The shop broke down the cost for me",
            "I backed into the garage",
            "I blew the dust off the filter",
            "I bought a wrecked Civic for parts",
            "It was in an accident before I bought it",
            "I unplugged it by accident",
            "Clean title, accident free",
            "I got stuck on step two",
            "I need it for a long day tomorrow",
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
            "It was only a flat tyre",
            "I had a flat tire but I fixed it",
            "I got the flat tire fixed",
            "It wouldn't start but now it does",
            "It wouldn't start but I got it going",
            "I had a dead battery last week but it's good now",
            "The battery died last winter and I got a new one",
        ),
    )

    @Test
    fun aPartThatHeReplacedAndThatStillFailsIsBadNews() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf(
            "I replaced the battery and it still won't start",
            "I changed the fuse and then it blew up",
            "I fixed it and it died again",
            "I put in a new battery and it died again",
            "It died and they never fixed it",
            "It's not dead, it just won't start",
        ),
    )

    @Test
    fun swearingAloneIsNoBadNews() = assertAllHearSomethingOtherThan(OhMan, Ugh, said = listOf("Damn, that was quick", "Holy crap, this thing is smart"))
}
