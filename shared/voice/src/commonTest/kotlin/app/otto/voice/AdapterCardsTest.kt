package app.otto.voice

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals

class AdapterCardsTest {
    private val onTheGti = CarOnCall(gtiWithACatalystCode, CardOwner.of(gtiWithACatalystCode))
    private val civic = civicWithTwoCodes.copy(id = CarId("Civic"))
    private val bothPicks =
        "Two that work with me on Android and iPhone are the OBDLink CX, about 80 dollars, and the Veepeak OBDCheck BLE Plus, about 40, both on Amazon."

    private fun CallCards.listings(): List<String?> = deck.value.cards.map { (it as? CallCard.Adapter)?.pick?.listing }

    @Test
    fun namingBothPicksShowsACardForEachWithItsAmazonListing() {
        val cards = CallCards()
        cards.ottoSaid(bothPicks, 0, onTheGti)
        assertEquals(listOf("https://www.amazon.com/dp/B08NFLL3NT", "https://www.amazon.com/dp/B076XVQMVS"), cards.listings())
    }

    @Test
    fun aBrandInAnyCaseShowsItsCard() {
        val cards = CallCards()
        cards.ottoSaid("The veepeak is a good one.", 0, onTheGti)
        assertEquals(listOf("https://www.amazon.com/dp/B076XVQMVS"), cards.listings())
    }

    @Test
    fun wordsThatNameNoPickShowNoAdapterCard() {
        val cards = CallCards()
        cards.ottoSaid("Cheap ELM327 clones work too, but they're slower and can miss data, so I don't recommend them.", 0, onTheGti)
        assertEquals(emptyList(), cards.deck.value.cards)
    }

    @Test
    fun aPickSpokenWithASpaceOrInSlangStillShowsItsCard() {
        val cards = CallCards()
        cards.ottoSaid("I'd grab the OBD Link CX for around 80 bucks, or the Vee-peak for around 40.", 0, onTheGti)
        assertEquals(listOf("https://www.amazon.com/dp/B08NFLL3NT", "https://www.amazon.com/dp/B076XVQMVS"), cards.listings())
    }

    @Test
    fun theUsersOwnConnectedAdapterShowsNoCard() {
        val cards = CallCards()
        cards.ottoSaid("Your OBDLink CX is plugged in.", 0, onTheGti)
        cards.ottoSaid("You're connected to the OBDLink CX, and the first read found one code.", 0, onTheGti)
        assertEquals(emptyList(), cards.deck.value.cards)
    }

    @Test
    fun aMoveToAnotherCarKeepsTheAdapterCardsAndDropsTheCodeCards() {
        val cards = CallCards()
        cards.heardSaying("Your GTI has P0420 stored. $bothPicks", onTheGti)
        cards.heardSaying("Now for the Civic.", CarOnCall(civic, CardOwner.of(civic)))
        assertEquals(listOf("OBDLink CX", "Veepeak OBDCheck BLE Plus"), cards.deck.value.cards.map { it.subject })
    }
}
