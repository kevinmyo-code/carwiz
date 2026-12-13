package app.otto.voice

object NoKnowledge : VehicleKnowledge {
    override suspend fun lookUp(vehicle: VehicleKey) = KnowledgeLookup.Unavailable("this test looks up no vehicle knowledge")
}
