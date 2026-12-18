enum HomeWords {
    static let noCar = "No car yet"
    static let noCarLine = "Add one in the garage, or plug in an adapter and scan."
    static let topCode = "Top code"

    static func stats(_ facts: HomeFacts) -> [StatusBlock.Stat] {
        let stats: [StatusBlock.Stat?] = [
            facts.codes.map { StatusBlock.Stat(label: "Codes", value: String($0)) },
            facts.monitors.map { StatusBlock.Stat(label: "Monitors", value: "\($0.ready) of \($0.total)") },
            facts.odometer.map { StatusBlock.Stat(label: "Odometer, \($0.unit)", value: AboutCarWords.distance($0.reading)) },
        ]
        return stats.compactMap { $0 }
    }
}
