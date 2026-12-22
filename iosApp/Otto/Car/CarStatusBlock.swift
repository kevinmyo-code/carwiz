import SwiftUI

struct CarStatusBlock: View {
    let facts: CarFacts
    let onScan: () -> Void
    let onClear: (() -> Void)?

    var body: some View {
        StatusBlock(
            tone: facts.health.inTrouble ? .alert : .plain,
            icon: facts.health.icon,
            word: GarageWords.health(facts.health),
            line: GarageWords.scanLine(facts.health),
            stats: stats,
            foot: AnyView(CodesButtons(onScan: onScan, onClear: onClear))
        )
    }

    private var stats: [StatusBlock.Stat] {
        let stats: [StatusBlock.Stat?] = [
            facts.codes.map { StatusBlock.Stat(label: Words.homeStatCodes, value: String($0)) },
            facts.monitors.map { StatusBlock.Stat(label: Words.homeStatMonitors, value: Words.homeStatMonitorsValue($0.ready, $0.total)) },
            facts.odometer.map { StatusBlock.Stat(label: $0.estimated ? Words.homeStatOdometerEstimated($0.unit) : Words.homeStatOdometer($0.unit), value: AboutCarWords.distance($0.reading)) },
        ]
        return stats.compactMap { $0 }
    }
}
