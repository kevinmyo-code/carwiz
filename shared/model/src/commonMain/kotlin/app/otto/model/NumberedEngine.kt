package app.otto.model

enum class CylinderOrder { BankByBank, Alternating }

data class NumberedEngine(val plan: EnginePlan, val order: CylinderOrder) {
    val banks: List<List<Int>>
        get() = List(plan.layout.banks) { bank ->
            List(plan.layout.rows) { row ->
                when (order) {
                    CylinderOrder.BankByBank -> bank * plan.layout.rows + row + 1
                    CylinderOrder.Alternating -> row * plan.layout.banks + bank + 1
                }
            }
        }

    fun seatOf(cylinder: Int): CylinderSeat? = banks.withIndex().firstNotNullOfOrNull { (bank, numbers) ->
        numbers.indexOf(cylinder).takeIf { it >= 0 }?.let { CylinderSeat(bank, it) }
    }

    fun swapPartnerOf(cylinder: Int): Int? = seatOf(cylinder)?.let { seat ->
        banks[seat.bank].let { it.getOrNull(seat.row + 1) ?: it.getOrNull(seat.row - 1) }
    }
}

data class CylinderSeat(val bank: Int, val row: Int)
