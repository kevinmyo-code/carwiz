package app.otto.voice

internal class HardCases {
    private val read = mutableMapOf<String, Set<HardCaseClue>>()

    fun of(userLines: List<String>, car: CarSnapshot): HardCase? {
        val heard = userLines.map { read.getOrPut(it) { HardCaseClue.heardIn(it) } }.fold(emptySet(), ::after)
        val codes = codesRead(car)
        val story = Story(heard, noCode = codes?.isEmpty() ?: (HardCaseClue.NoCodes in heard))
        return rules.firstOrNull { (_, holds) -> holds(story) }?.first
    }

    private companion object {
        class Story(val heard: Set<HardCaseClue>, val noCode: Boolean) {
            fun has(vararg clues: HardCaseClue): Boolean = clues.any(heard::contains)
        }

        val rules: List<Pair<HardCase, (Story) -> Boolean>> = listOf(
            HardCase.PartDidNotFixIt to { story: Story ->
                story.has(HardCaseClue.PartReplaced) && story.has(HardCaseClue.NotFixed) || story.has(HardCaseClue.PartReplaced, HardCaseClue.PartHelped) && story.has(HardCaseClue.CameBack)
            },
            HardCase.ShopCouldNotFindIt to { story: Story -> story.has(HardCaseClue.ShopStumped) },
            HardCase.ComesAndGoesWithNoCode to { story: Story -> story.noCode && story.has(HardCaseClue.ComesAndGoes) },
            HardCase.ChecksFineWithNoCode to { story: Story -> story.noCode && story.has(HardCaseClue.ChecksFine) && story.has(HardCaseClue.Trouble) },
        )

        fun after(before: Set<HardCaseClue>, line: Set<HardCaseClue>): Set<HardCaseClue> {
            val all = before + line
            val stays = HardCaseClue.NotFixed in line || HardCaseClue.CameBack in line
            return when {
                HardCaseClue.Fixed in line && !stays -> all.intersect(setOf(HardCaseClue.NoCodes, HardCaseClue.PartHelped)) + setOfNotNull(HardCaseClue.PartHelped.takeIf { HardCaseClue.PartReplaced in all })
                HardCaseClue.ShopFoundIt in line -> all - setOf(HardCaseClue.ShopStumped, HardCaseClue.ShopFoundIt)
                else -> all
            }
        }

        fun codesRead(car: CarSnapshot): List<CarCode>? = when (car) {
            is CarSnapshot.Scanned -> car.codes
            is CarSnapshot.Guest -> car.guest.scan?.takeIf { it.storedCodesRead }?.codes
            CarSnapshot.NoCar, is CarSnapshot.NotScanned -> null
        }
    }
}
