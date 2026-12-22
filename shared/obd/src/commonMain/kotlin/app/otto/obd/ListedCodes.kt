package app.otto.obd

internal data class ListedCodes(val codes: List<DtcCode>, val whole: Boolean)

internal fun listedIn(answers: CarAnswers, can: Boolean): ListedCodes {
    val lists = answers.messages.map { codesIn(it.drop(1), can) }
    return ListedCodes(lists.flatMap(ListedCodes::codes), answers.whole && lists.all(ListedCodes::whole))
}

private fun codesIn(payload: List<Int>, can: Boolean): ListedCodes {
    val pairs = (if (can) payload.drop(1) else payload).chunked(2).filter { it.size == 2 }
    val listed = if (can) payload.firstOrNull() ?: 0 else pairs.size
    val codes = pairs.take(listed).filter { (high, low) -> high != 0 || low != 0 }.map { (high, low) -> DtcCode.of(high, low) }
    return ListedCodes(codes, whole = pairs.size >= listed)
}

internal fun Reading<ListedCodes>.fallsShortOf(counted: Int?): Boolean = when (this) {
    is Reading.Read -> !value.whole || value.codes.size < (counted ?: 0)
    Reading.NotRead.ProtocolUnknown -> false
    is Reading.NotRead -> (counted ?: 0) > 0
}

internal fun Reading<ListedCodes>.settledBy(second: Reading<ListedCodes>, counted: Int?): Reading<List<DtcCode>> = second.decode { list ->
    val longEnough = if (counted == null) list.whole else list.codes.size >= counted
    val sameAgain = list.whole && list.codes.isNotEmpty() && second == this
    list.codes.takeIf { longEnough || sameAgain }?.distinct()
}
