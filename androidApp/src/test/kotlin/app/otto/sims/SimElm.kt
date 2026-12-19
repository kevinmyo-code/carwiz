package app.otto.sims

class SimElm(private var car: SimCar, private val gauges: SimGauges) {
    private var echo = true
    private var linefeeds = false

    @Synchronized
    fun reply(line: String): String {
        val command = line.filterNot(Char::isWhitespace).uppercase()
        val answer = car.answer(command, gauges)
        car = car.after(command)
        val echoed = if (echo) line.trim() + LINE_END else ""
        when (command) {
            "ATZ", "ATWS", "ATD" -> {
                echo = true
                linefeeds = false
            }
            "ATE0" -> echo = false
            "ATE1" -> echo = true
            "ATL0" -> linefeeds = false
            "ATL1" -> linefeeds = true
        }
        val end = if (linefeeds) "$LINE_END\n" else LINE_END
        return (echoed + answer + LINE_END + LINE_END).replace(LINE_END, end) + PROMPT
    }

    @Synchronized
    fun restore(car: SimCar) {
        this.car = car
    }

    private companion object {
        const val LINE_END = "\r"
        const val PROMPT = ">"
    }
}
