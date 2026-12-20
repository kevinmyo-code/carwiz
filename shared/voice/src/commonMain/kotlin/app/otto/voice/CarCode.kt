package app.otto.voice

data class CarCode(val code: String, val meaning: String, val pendingOnly: Boolean = false, val source: MeaningSource = MeaningSource.Generic)

enum class MeaningSource { Generic, MakerList, MakerUnknown, MakerBulletin }
