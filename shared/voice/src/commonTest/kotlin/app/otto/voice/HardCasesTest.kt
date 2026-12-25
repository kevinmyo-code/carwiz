package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class HardCasesTest {
    private class Call(vararg val said: String, val car: CarSnapshot = gtiNotSetUp, val expected: HardCase?)

    private val clean = gtiClearAfterARepair
    private val coded = gtiWithACatalystCode

    private val calls = listOf(
        Call("I replaced the battery and the starter and it still won't start in the morning.", expected = HardCase.PartDidNotFixIt),
        Call("I replaced the ignition coil last month.", "It still dies at red lights.", expected = HardCase.PartDidNotFixIt),
        Call("It still dies at red lights.", "I already swapped out the crank sensor.", expected = HardCase.PartDidNotFixIt),
        Call("They put in a new alternator, but the battery light came back on.", expected = HardCase.PartDidNotFixIt),
        Call("Replacing the coil didn't fix it.", expected = HardCase.PartDidNotFixIt),
        Call("I had the fuel pump replaced and that fixed it for about two weeks.", expected = HardCase.PartDidNotFixIt),
        Call("A new thermostat fixed it.", "Then last week it started overheating again.", expected = HardCase.PartDidNotFixIt),
        Call("i changed the plugs and the coils, didnt help", expected = HardCase.PartDidNotFixIt),
        Call("I replaced the oxygen sensor. Same code.", "Yeah, the exact same code.", car = coded, expected = HardCase.PartDidNotFixIt),
        Call("It keeps stalling even after the repair.", expected = HardCase.PartDidNotFixIt),
        Call("The starter was replaced twice, nothing changed.", expected = HardCase.PartDidNotFixIt),

        Call(
            "My GTI sometimes shakes when I pull away from a light. The shop replaced the motor mounts and a coil, and it was fine for a few weeks, but the problem came back.",
            expected = HardCase.PartDidNotFixIt,
        ),
        Call("So I've already thrown a new MAF sensor at it, no luck.", expected = HardCase.PartDidNotFixIt),
        Call("We had the injectors changed and it's back to misfiring again.", expected = HardCase.PartDidNotFixIt),
        Call("I've replaced the coil pack, plugs, wires, you name it, and the misfire is still there.", expected = HardCase.PartDidNotFixIt),

        Call("The mechanic rebuilt the carburetor and it still floods, it's got the same problem.", expected = HardCase.PartDidNotFixIt),
        Call("Just put a starter in it last week and now it's clicking again.", expected = HardCase.PartDidNotFixIt),
        Call("I had the transmission rebuilt but it continues to slip.", expected = HardCase.PartDidNotFixIt),

        Call("I put a new water pump on it and it's overheating again.", expected = HardCase.PartDidNotFixIt),

        Call("I've put on a new gas cap, twice, and the light came back.", expected = HardCase.PartDidNotFixIt),
        Call("I've put on two new gas caps, and the engine light still came back.", expected = HardCase.PartDidNotFixIt),
        Call("It's had three new batteries and it still won't start.", expected = HardCase.PartDidNotFixIt),
        Call("I've been through two new alternators and it's still whining.", expected = HardCase.PartDidNotFixIt),
        Call("They put in new switches, and it still cuts out.", expected = HardCase.PartDidNotFixIt),
        Call("Two new throttle bodies later, it still stalls.", expected = HardCase.PartDidNotFixIt),

        Call("I replaced the alternator and that fixed it.", expected = null),
        Call("I need two new batteries, it still won't start.", expected = null),
        Call("I put in two new batteries and it runs great.", expected = null),
        Call("I put the battery on the charger and it still won't start.", expected = null),
        Call("I replaced the starter so it doesn't click again.", expected = null),
        Call("We got the AC compressor replaced, so it's cold again.", expected = null),
        Call("I replaced the battery. Now can you still read the codes?", expected = null),
        Call("It's leaking oil. I replaced the valve cover gasket and it's dry now.", expected = null),
        Call("I replaced the thermostat because it was overheating, and it hasn't overheated since.", expected = null),
        Call("I replaced the alternator last week. What oil does it take?", expected = null),
        Call("Can you remind me when I replaced the battery?", "Is there still anything due?", expected = null),
        Call("I want to log that I replaced the serpentine belt.", "Still on schedule?", expected = null),
        Call("I just had the timing belt changed. How long is it still good for?", expected = null),
        Call("I put a new battery in and it starts fine now.", "I still have the old one.", expected = null),
        Call("I replaced the cabin filter and it still smells.", expected = null),
        Call("I replaced the alternator and it runs great.", "The radio still has a problem though.", expected = null),
        Call("The new battery fixed it.", "No problems since.", expected = null),
        Call("I replaced the coil and it hasn't come back.", expected = null),
        Call("I just changed the oil and the filter.", "It still smells a bit like oil.", expected = null),
        Call("I replaced the brake pads and they still squeal.", expected = null),
        Call("I changed the engine oil and it's still leaking.", expected = null),
        Call("I put new tires on and it still shakes.", expected = null),
        Call("Should I get the coil replaced? It still misfires.", expected = null),
        Call("It still misfires, so I'm going to have the coils replaced.", expected = null),
        Call("How much is a new alternator? It still whines.", expected = null),
        Call("I haven't replaced the coil yet and it still misfires.", expected = null),
        Call("If I replaced the coil, would it still misfire?", expected = null),
        Call("I replaced the fuel pump last week.", "Are you still there?", expected = null),
        Call("The window didn't work, so I replaced the motor.", expected = null),
        Call("It was still leaking, so I replaced the gasket.", expected = null),
        Call("I replaced the battery, and I came back from work fine.", expected = null),
        Call("The previous owner replaced the transmission. It still slips.", expected = null),
        Call("I replaced the battery in the key fob and it still doesn't unlock.", expected = null),

        Call("The shop couldn't find anything wrong with it.", expected = HardCase.ShopCouldNotFindIt),
        Call("My mechanic can't reproduce it, even after driving it all day.", expected = HardCase.ShopCouldNotFindIt),
        Call("Two shops have looked at it and nobody can figure it out.", expected = HardCase.ShopCouldNotFindIt),
        Call("The dealer said there's nothing wrong with it.", expected = HardCase.ShopCouldNotFindIt),
        Call("I took it in and they found nothing.", expected = HardCase.ShopCouldNotFindIt),
        Call("the mechanic doesnt know whats wrong", expected = HardCase.ShopCouldNotFindIt),
        Call("The mechanic is stumped.", car = coded, expected = HardCase.ShopCouldNotFindIt),
        Call("The dealership wasn't able to duplicate the problem.", expected = HardCase.ShopCouldNotFindIt),

        Call("I've had it to three mechanics and none of them could figure out what it is.", expected = HardCase.ShopCouldNotFindIt),
        Call("The shop drove it for days and couldn't get it to act up.", expected = HardCase.ShopCouldNotFindIt),
        Call("They said they can't find the cause.", expected = HardCase.ShopCouldNotFindIt),

        Call("The shop couldn't find my appointment.", expected = null),
        Call("The dealer kept it for a week, and they were unable to duplicate the issue.", expected = HardCase.ShopCouldNotFindIt),
        Call("My mechanic has no idea what's causing it.", expected = HardCase.ShopCouldNotFindIt),

        Call("My mechanic never figured I'd keep it this long.", expected = null),
        Call("They don't make it anymore.", expected = null),
        Call("The guy at the parts store couldn't find the right belt.", expected = null),
        Call("My wife said she doesn't know what oil it takes.", expected = null),
        Call("He couldn't find it in blue.", expected = null),
        Call("The dealer didn't tell me anything about the recall.", expected = null),
        Call("Do you know what's wrong with it, or should the shop look?", expected = null),
        Call("They don't know how many miles it has.", expected = null),
        Call("The shop couldn't find the part.", expected = null),
        Call("The shop can't fix it until Monday.", expected = null),
        Call("The first shop couldn't find it, but the second one found a bad ground.", "They found the problem and fixed it.", expected = null),
        Call("I couldn't find the oil cap.", expected = null),
        Call("The shop found a leak in the hose.", expected = null),
        Call("Can the shop see what the problem is?", expected = null),

        Call("It's an intermittent no start.", car = clean, expected = HardCase.ComesAndGoesWithNoCode),
        Call("The noise comes and goes.", car = clean, expected = HardCase.ComesAndGoesWithNoCode),
        Call("Sometimes it just dies at a light.", "No, there's no check engine light.", expected = HardCase.ComesAndGoesWithNoCode),
        Call("Every now and then it won't start after a long drive.", car = clean, expected = HardCase.ComesAndGoesWithNoCode),
        Call("It stalls randomly and it doesn't throw any codes.", expected = HardCase.ComesAndGoesWithNoCode),

        Call("Sometimes it just dies at a light.", expected = null),
        Call("Sometimes it just dies at a light.", "There are no codes.", car = coded, expected = null),
        Call("The shaking comes and goes.", car = coded, expected = null),
        Call("Sometimes I drive it to work.", car = clean, expected = null),
        Call("I only drive it once in a while, and it runs fine.", car = clean, expected = null),
        Call("Can you check for problems every once in a while?", car = clean, expected = null),
        Call("My intermittent wipers are too slow.", car = clean, expected = null),
        Call("It used to stall sometimes.", car = clean, expected = null),
        Call("I turned the key on and off, and there's no noise.", car = clean, expected = null),

        Call("It cranks but won't start. Compression is good and spark is fine.", car = clean, expected = HardCase.ChecksFineWithNoCode),
        Call("It idles rough. No codes, and everything checks out.", expected = HardCase.ChecksFineWithNoCode),
        Call("It hesitates when I pull away.", "I've checked everything.", car = clean, expected = HardCase.ChecksFineWithNoCode),
        Call("It passed all the tests.", "But it's losing power uphill.", car = clean, expected = HardCase.ChecksFineWithNoCode),

        Call("Everything looks good, no problems at all.", car = clean, expected = null),
        Call("It idles rough. The battery tested bad.", car = clean, expected = null),
        Call("It idles rough. Compression is good.", expected = null),
        Call("What does it mean when it idles rough?", car = clean, expected = null),
        Call("I'm due for an oil change.", car = clean, expected = null),
        Call("I replaced the plugs myself, are you still sure it's the coil?", expected = null),
        Call("The battery light is on. I replaced the alternator in 2019.", expected = null),
        Call("I changed the wiper motor, everything works great.", expected = null),
        Call("The shop said I need new struts. It still drives fine.", expected = null),
        Call("They replaced the engine under warranty and it's been perfect.", "I still get a rattle from the trunk.", expected = null),
        Call("Do I still need to change the transmission fluid if it was rebuilt?", expected = null),
        Call("I bought a new starter but I haven't put it in, and it still clicks.", expected = null),
        Call("I replaced the coil, and now the light went off and it hasn't come back on.", expected = null),
        Call("My daughter's car has a new battery. It's back at the house.", expected = null),
        Call("The mechanic couldn't get to it.", expected = null),
        Call("Nobody told me it had a recall.", expected = null),
        Call("The dealer can't see me until next week.", expected = null),
        Call("They never fix anything for free.", expected = null),
        Call("Is it normal for the fan to go on and off?", car = clean, expected = null),
        Call("Sometimes I forget to check the oil.", car = clean, expected = null),
        Call("The tests came back fine, thanks.", car = clean, expected = null),
        Call("I had the head gasket done in the spring and it's still losing coolant.", expected = HardCase.PartDidNotFixIt),
        Call("New fuel pump, new filter, still cranks but no start.", expected = HardCase.PartDidNotFixIt),
        Call("Dealer replaced the TCM, three weeks later it's slipping again.", expected = HardCase.PartDidNotFixIt),
        Call("The mechanic scanned it and said he can't find a problem.", expected = HardCase.ShopCouldNotFindIt),
        Call("It'll randomly shut off while I'm driving.", car = clean, expected = HardCase.ComesAndGoesWithNoCode),
        Call("Hey Otto, how are you?", expected = null),
        Call(expected = null),
    )

    @Test
    fun aHardCaseIsReadFromWhatTheUserSaidAcrossTheCall() {
        val wrong = calls.mapNotNull { call ->
            val case = HardCases().of(call.said.toList(), call.car)
            "${call.said.toList()}: expected ${call.expected}, got $case, from ${call.said.map(HardCaseClue::heardIn)}".takeIf { case != call.expected }
        }
        assertEquals(emptyList(), wrong, wrong.joinToString("\n"))
    }
}
