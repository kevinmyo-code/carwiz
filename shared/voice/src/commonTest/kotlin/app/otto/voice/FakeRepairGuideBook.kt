package app.otto.voice

import app.otto.model.CarDetails

class FakeRepairGuideBook(private val guides: List<GuideFacts>) : RepairGuideBook {
    val asked = mutableListOf<CarDetails>()

    override fun forCar(car: CarDetails): List<GuideFacts> = guides.also { asked += car }
}

object NoRepairGuides : RepairGuideBook {
    override fun forCar(car: CarDetails): List<GuideFacts> = error("repair_guide is not set up in this test")
}
