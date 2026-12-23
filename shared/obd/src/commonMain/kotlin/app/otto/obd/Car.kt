package app.otto.obd

import app.otto.model.Vin

enum class CodeKind(internal val service: Int) {
    Stored(0x03),
    Pending(0x07),
    Permanent(0x0A),
}

class Car internal constructor(
    private val elm: Elm327,
    val protocol: ObdProtocol?,
    private val beforeEachRequest: suspend () -> Unit = {},
) {
    private val olderThanCan = protocol?.isCan != true

    suspend fun vin(): Reading<Vin> = answers(listOf(0x09, 0x02), HiddenReply.Vin, noDataLosesTheNextAnswer = olderThanCan)
        .decode { vinOf(it.messages) }
        .also { elm.log("read VIN: ${it::class.simpleName}") }

    suspend fun codes(kind: CodeKind): Reading<List<DtcCode>> = when (kind) {
        CodeKind.Stored -> storedCodes(listed(kind), readiness())
        CodeKind.Pending, CodeKind.Permanent -> listed(kind).decode { list -> list.codes.takeIf { list.whole }?.distinct() }.logged("$kind codes")
    }

    internal suspend fun storedCodes(listed: Reading<ListedCodes>, readiness: Reading<Readiness>): Reading<List<DtcCode>> {
        val counted = (readiness as? Reading.Read)?.value?.storedCodeCount
        val settled = if (listed.fallsShortOf(counted)) {
            elm.log("asking again for the stored codes: counted=$counted listed=$listed")
            listed.settledBy(listed(CodeKind.Stored), counted)
        } else {
            listed.decode { it.codes.distinct() }
        }
        return settled.logged("${CodeKind.Stored} codes")
    }

    internal suspend fun listed(kind: CodeKind): Reading<ListedCodes> {
        val protocol = protocol ?: return Reading.NotRead.ProtocolUnknown
        return answers(listOf(kind.service)).decode { listedIn(it, protocol.isCan) }
    }

    suspend fun clearCodes(): ClearReply {
        beforeEachRequest()
        return elm.clearIfParked().also { elm.log("clear codes: $it") }
    }

    suspend fun readiness(): Reading<Readiness> =
        answers(listOf(0x01, 0x01)).decode { answers -> readinessOf(answers.messages).takeIf { answers.whole } }.logged("readiness")

    suspend fun supportedLive(): Reading<LiveSupport> = supported(liveRanges) { listOf(LIVE_SERVICE, it) }.decode { supported ->
        LiveSupport(livePidsIn(supported), OxygenSensorLayout.reportedIn(supported))
    }.logged("live support")

    suspend fun live(pid: LivePid): Reading<Double> = value(listOf(LIVE_SERVICE, pid.pid), pid::valueIn)

    suspend fun odometer(): Reading<CarOdometer> = when (val supported = supported(odometerRanges) { listOf(LIVE_SERVICE, it) }) {
        is Reading.NotRead -> supported
        is Reading.Read ->
            if (ODOMETER_PID in supported.value) value(listOf(LIVE_SERVICE, ODOMETER_PID), ::kilometresIn, HiddenReply.Odometer) else Reading.Read(CarOdometer.NotSupported)
    }.also { elm.log("read odometer: ${it.withoutValue()}") }

    internal suspend fun sinceCodesCleared(): SinceCodesCleared = when (val supported = supported(sinceClearedRanges) { listOf(LIVE_SERVICE, it) }) {
        is Reading.NotRead -> SinceCodesCleared(supported, supported)
        is Reading.Read -> SinceCodesCleared(count(ClearedPid.WarmUps, supported.value), count(ClearedPid.Kilometres, supported.value))
    }.also { elm.log("read since codes cleared: warm-ups ${it.warmUps.withoutCount()}, kilometres ${it.kilometres.withoutCount()}") }

    internal suspend fun kilometresCounted(): KilometresCounted? {
        val supported = (supported(sinceClearedRanges) { listOf(LIVE_SERVICE, it) } as? Reading.Read)?.value.orEmpty()
        if (ClearedPid.Kilometres.pid !in supported) return null.also { elm.log("read distance count: not reported") }
        val request = listOf(LIVE_SERVICE, ClearedPid.Kilometres.pid)
        val read = answers(request, HiddenReply.SinceCleared).decode { answers ->
            answers.messages.takeIf { answers.whole }?.mapNotNull { ClearedPid.Kilometres.countIn(it.drop(request.size)) }?.filterNot(ClearedCount::atLeast)
        }
        val counts = (read as? Reading.Read)?.value.orEmpty().map(ClearedCount::value)
        elm.log("read distance count: from ${counts.size} computers")
        return counts.maxOrNull()?.let { KilometresCounted(it, counts.size) }
    }

    private suspend fun count(pid: ClearedPid, supported: Set<Int>): Reading<ClearedCount> =
        if (pid.pid in supported) askData(listOf(LIVE_SERVICE, pid.pid), HiddenReply.SinceCleared).decode { data -> data.mapNotNull(pid::countIn).oneToTrust() } else Reading.NotRead.NoData

    internal suspend fun outsideAir(): OutsideAir? {
        val supported = (supported(outsideRanges) { listOf(LIVE_SERVICE, it) } as? Reading.Read)?.value.orEmpty()
        val read = OutsideAir(outside(OutsidePid.Temperature, supported), outside(OutsidePid.Pressure, supported))
        elm.log("read outside air: temperature ${read.celsius != null}, pressure ${read.pressureKpa != null}")
        return read.takeIf { it != OutsideAir() }
    }

    private suspend fun outside(pid: OutsidePid, supported: Set<Int>): Double? =
        if (pid.pid in supported) (value(listOf(LIVE_SERVICE, pid.pid), pid::valueIn, HiddenReply.OutsideAir) as? Reading.Read)?.value else null

    suspend fun freezeFrame(): Reading<FreezeFrame> = freezeFrame(cap = null)

    internal suspend fun cappedFreezeFrame(): Reading<FreezeFrame> = freezeFrame(FrameCap(elm.time.markNow()))

    private suspend fun freezeFrame(cap: FrameCap?): Reading<FreezeFrame> =
        when (val causes = askData(frameRequest(FRAME_CAUSE_PID)).decode(::frameCausesIn)) {
            is Reading.NotRead -> causes
            is Reading.Read -> causes.value.firstOrNull()?.let { frameStoredBy(it, cap) } ?: Reading.Read(FreezeFrame.NoneStored)
        }.logged("freeze frame")

    suspend fun monitorTests(): Reading<MonitorTests> {
        val protocol = protocol ?: return Reading.NotRead.ProtocolUnknown.logged("monitor tests")
        if (!protocol.isCan) return Reading.Read(MonitorTests.OlderProtocol).logged("monitor tests")
        return when (val supported = supported(monitorRanges) { listOf(TEST_SERVICE, it) }) {
            is Reading.NotRead -> supported
            is Reading.Read -> monitorsIn(supported.value).takeIf { it.isNotEmpty() }
                ?.let { monitors -> Reading.Read(MonitorTests.Results(monitors.associateWith { testsOf(it) })) }
                ?: Reading.Read(MonitorTests.NoneSupported)
        }.logged("monitor tests")
    }

    private suspend fun testsOf(monitor: MonitorId): Reading<List<MonitorTest>> =
        ask(listOf(TEST_SERVICE, monitor.id)).decode { messages -> testsIn(messages.map { it.drop(1) }, monitor) }

    private suspend fun frameStoredBy(code: DtcCode, cap: FrameCap?): Reading<FreezeFrame> = when (val supported = supported(liveRanges, ::frameRequest)) {
        is Reading.NotRead -> supported
        is Reading.Read -> Reading.Read(
            FreezeFrame.Stored(
                code = code,
                values = frameValues(livePidsIn(supported.value), cap),
                oxygenSensors = OxygenSensorLayout.reportedIn(supported.value),
            ),
        )
    }

    private suspend fun frameValues(pids: Set<LivePid>, cap: FrameCap?): Map<LivePid, Reading<Double>> = pids.associateWith { pid ->
        if (cap?.reached() == true) Reading.NotRead.NotAsked else value(frameRequest(pid.pid), pid::valueIn).also { cap?.count(it) }
    }

    private suspend fun supported(ranges: List<Int>, request: (Int) -> List<Int>): Reading<Set<Int>> {
        val supported = mutableSetOf<Int>()
        for (range in ranges) {
            if (range != 0 && range !in supported) break
            when (val reading = askData(request(range)).decode { supportedIn(it, range) }) {
                is Reading.NotRead -> return reading
                is Reading.Read -> supported += reading.value
            }
        }
        return Reading.Read(supported)
    }

    private suspend fun <T> value(request: List<Int>, valueIn: (List<Int>) -> T?, hides: HiddenReply? = null): Reading<T> =
        askData(request, hides).decode { data -> data.firstNotNullOfOrNull(valueIn) }

    private suspend fun askData(request: List<Int>, hides: HiddenReply? = null): Reading<List<List<Int>>> =
        ask(request, hides).decode { messages -> messages.map { it.drop(request.size) } }

    internal suspend fun bmwEngineFaults(): Reading<BmwFaults> {
        beforeEachRequest()
        return elm.bmwEngineFaults()
    }

    internal fun waitingBeforeEachRequest(wait: suspend () -> Unit): Car = Car(elm, protocol, wait)

    private suspend fun ask(request: List<Int>, hides: HiddenReply? = null): Reading<List<List<Int>>> = answers(request, hides).decode { it.messages }

    private suspend fun answers(request: List<Int>, hides: HiddenReply? = null, noDataLosesTheNextAnswer: Boolean = false): Reading<CarAnswers> {
        beforeEachRequest()
        return elm.request(request, noDataMeansAsleep = olderThanCan, hides = hides, noDataLosesTheNextAnswer = noDataLosesTheNextAnswer)
    }

    private fun <T> Reading<T>.logged(what: String): Reading<T> = also { elm.log("read $what: $it") }
}

private fun Reading<CarOdometer>.withoutValue(): String = when (this) {
    is Reading.Read -> "Read(${value::class.simpleName})"
    is Reading.NotRead -> toString()
}

private fun Reading<ClearedCount>.withoutCount(): String = when (this) {
    is Reading.Read -> "Read"
    is Reading.NotRead -> toString()
}

internal const val LIVE_SERVICE = 0x01
private const val VIN_LENGTH = 17
private const val VIN_ITEM_COUNT = 1
private const val LEGACY_VIN_LINES = 5
private const val LEGACY_VIN_LINE_BYTES = 4
private val PRINTABLE = 0x20..0x7E

private fun livePidsIn(supported: Set<Int>): Set<LivePid> = LivePid.entries.filter { it.pid in supported }.toSet()

private fun vinOf(messages: List<List<Int>>): Vin? {
    val candidates = messages.mapNotNull(::vinInMessage).ifEmpty { legacyVins(messages) }
    return candidates.mapNotNull(::validVin).distinct().singleOrNull()
}

private fun vinInMessage(message: List<Int>): String? {
    val afterMarker = message.drop(2)
    val items = if (afterMarker.size > VIN_LENGTH && afterMarker.first() == VIN_ITEM_COUNT) afterMarker.drop(1) else afterMarker
    val vin = items.dropWhile { it == 0 }
    return if (vin.size < VIN_LENGTH) null else ascii(vin.take(VIN_LENGTH))
}

private fun legacyVins(messages: List<List<Int>>): List<String> {
    val units = mutableListOf<MutableMap<Int, List<Int>>>(mutableMapOf())
    for (message in messages.filter { it.size == 3 + LEGACY_VIN_LINE_BYTES && it[2] in 1..LEGACY_VIN_LINES }) {
        if (message[2] in units.last()) units += mutableMapOf<Int, List<Int>>()
        units.last()[message[2]] = message.drop(3)
    }
    return units.filter { it.size == LEGACY_VIN_LINES }
        .mapNotNull { lines -> ascii(lines.entries.sortedBy { it.key }.flatMap { it.value }.dropWhile { it == 0 }) }
}

private fun ascii(bytes: List<Int>): String? =
    if (bytes.all { it in PRINTABLE }) bytes.joinToString("") { it.toChar().toString() } else null

private fun validVin(text: String): Vin? = Vin.parse(text)?.takeIf { text.toSet().size > 1 }
