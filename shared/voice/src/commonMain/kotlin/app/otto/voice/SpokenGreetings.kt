package app.otto.voice

internal object SpokenGreetings {
    val lines: List<Greeting> = listOf(
        Greeting.Hello("Hi, this is Otto."),
        Greeting.Hello("Otto here."),
        Greeting.Hello("Hi, Otto speaking."),
        Greeting.Offer("Hi, this is Otto. How can I help?"),
        Greeting.Offer("Otto here. What can I do for you?"),
        Greeting.Offer("Hi, Otto speaking. What's going on with the car?"),
        Greeting.CarOffer("Hi, Otto here. How's ", " doing?"),
        Greeting.CarOffer("Otto here. What's going on with ", "?"),
    )

    fun fitting(opening: Opening): List<String> = lines.mapNotNull { it.said(opening) }
}
