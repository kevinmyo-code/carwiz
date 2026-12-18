import SwiftUI

struct CarStatusBlock: View {
    let facts: CarFacts

    var body: some View {
        StatusBlock(
            tone: facts.health.inTrouble ? .alert : .plain,
            icon: facts.health.icon,
            word: GarageWords.health(facts.health),
            line: GarageWords.scanLine(facts.health),
            stats: stats
        )
    }

    private var stats: [StatusBlock.Stat] {
        let stats: [StatusBlock.Stat?] = [
            facts.codes.map { StatusBlock.Stat(label: "Codes", value: String($0)) },
            facts.monitors.map { StatusBlock.Stat(label: "Monitors", value: "\($0.ready) of \($0.total)") },
            facts.odometer.map { StatusBlock.Stat(label: "Odometer, \($0.unit)", value: AboutCarWords.distance($0.reading)) },
        ]
        return stats.compactMap { $0 }
    }
}
