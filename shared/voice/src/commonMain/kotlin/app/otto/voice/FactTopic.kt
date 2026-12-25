package app.otto.voice

enum class FactTopic { Car, CarFound, OpenProblem, CodesCleared, Causes, RepairGuide, FluidLeak, Recalls, MonitorTests, ObdPort, PastDrives }

sealed interface CardLine {
    data class Fact(val name: String, val value: String) : CardLine

    data class Point(val title: String, val detail: String? = null, val number: Int? = null) : CardLine

    data class Step(val number: Int, val text: String) : CardLine
}
