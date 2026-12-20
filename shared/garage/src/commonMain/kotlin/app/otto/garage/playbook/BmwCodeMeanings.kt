package app.otto.garage.playbook

import app.otto.obd.BmwCode

enum class BmwBulletin(val number: String, nhtsaId: Int, val finding: String) {
    VanosGearBolts(
        "SI B12 14 12",
        10149287,
        "the bolts on a VANOS gear can loosen or break on N51, N52, and N55 sixes built from September 2009 to as late as " +
            "April 2012, with a rattle, lost power, and the check engine light",
    ),
    EccentricShaftSensorOil(
        "SI B11 06 16",
        10151300,
        "on N51 and N52 sixes, oil leaks past the Valvetronic sensor gasket into the sensor plug or the engine computer's " +
            "plug, with rough running, a crank but no start, or the check engine light",
    ),
    LeakPump(
        "SI B01 05 11",
        10150364,
        "the fuel tank leak check pump (DMTL) wears out on 2007 to 2009 X5 3.0si cars with the N52K, and BMW extended " +
            "its emissions warranty",
    ),
    ;

    val source: Bulletin = Bulletin("BMW", number, nhtsaId)
}

data class BmwCodeMeaning(val text: String, val bulletin: BmwBulletin)

object BmwCodeMeanings {
    private val meanings: Map<BmwCode, BmwCodeMeaning> = listOf(
        row(BmwBulletin.VanosGearBolts, "intake VANOS did not reach its cam position in a cold start", "2A7C"),
        row(BmwBulletin.VanosGearBolts, "intake VANOS failed the engine computer's cam timing test", "2A82"),
        row(BmwBulletin.VanosGearBolts, "exhaust VANOS did not reach its cam position in a cold start", "2A7A"),
        row(BmwBulletin.VanosGearBolts, "intake camshaft sticking, so VANOS cannot move it as asked", "2A87", "2D5A", "130104"),
        row(BmwBulletin.VanosGearBolts, "intake VANOS did not reach the cam position the engine computer asked for", "2D5B", "130108"),
        row(BmwBulletin.VanosGearBolts, "exhaust VANOS could not be controlled in a cold start", "2D54"),
        row(BmwBulletin.VanosGearBolts, "intake VANOS could not be controlled in a cold start", "2D55"),
        row(BmwBulletin.VanosGearBolts, "exhaust camshaft sticking, so VANOS cannot move it as asked", "2D60", "130304"),
        row(BmwBulletin.VanosGearBolts, "exhaust VANOS did not reach the cam position the engine computer asked for", "2D61", "130308"),
        row(BmwBulletin.VanosGearBolts, "intake camshaft sensor signal does not make sense", "2D9F", "130E11"),
        row(BmwBulletin.VanosGearBolts, "exhaust camshaft sensor signal does not make sense", "2DA1", "130F11"),
        row(BmwBulletin.VanosGearBolts, "intake camshaft sensor signal too high", "300C", "164020"),
        row(BmwBulletin.VanosGearBolts, "intake camshaft sensor signal too low", "300D", "164021"),
        row(BmwBulletin.VanosGearBolts, "exhaust camshaft sensor signal too high", "300E", "164030"),
        row(BmwBulletin.VanosGearBolts, "exhaust camshaft sensor signal too low", "300F", "164031"),
        row(BmwBulletin.EccentricShaftSensorOil, "Valvetronic eccentric shaft sensor reading does not make sense", "2A37"),
        row(BmwBulletin.EccentricShaftSensorOil, "Valvetronic eccentric shaft position does not make sense", "134E08"),
        row(BmwBulletin.EccentricShaftSensorOil, "Valvetronic eccentric shaft signal does not make sense", "2A47"),
        row(BmwBulletin.LeakPump, "fuel tank leak check pump (DMTL) fault", "2A17", "2B3A", "2B3B", "2B3C", "2B3D"),
    ).flatten().toMap()

    fun of(code: BmwCode): BmwCodeMeaning? = meanings[code]

    private fun row(bulletin: BmwBulletin, text: String, vararg codes: String): List<Pair<BmwCode, BmwCodeMeaning>> =
        codes.map { code -> checkNotNull(BmwCode.parse(code)) { "bad BMW code $code" } to BmwCodeMeaning(text, bulletin) }
}
