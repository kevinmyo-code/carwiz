import Foundation

enum LiveShots {
    static let all: [String: LiveShown] = [
        "livedata": LiveShown(
            status: .reading(7),
            focus: value("EngineSpeed", "Engine speed", "rpm", "750", LiveShown.Stats(low: "740", high: "2,404", average: "1,052"), engineSpeed),
            others: [
                value("EngineLoad", "Engine load", "%", "29.1", nil) { 22 + 8 * sin($0 / 15) },
                value("CoolantTemperature", "Coolant temperature", "°C", "91", nil) { 88 + 3 * sin($0 / 40) },
                value("ShortTermFuelTrimBank1", "Short term fuel trim bank 1", "%", "-0.9", nil) { 2 + 3 * sin($0 / 7) },
                value("LongTermFuelTrimBank1", "Long term fuel trim bank 1", "%", "+8.4", nil) { 9 + sin($0 / 25) },
                value("IntakeAirTemperature", "Intake air temperature", "°C", "33", nil) { 34 + 2 * sin($0 / 30) },
                value("ControlModuleVoltage", "Control module voltage", "V", "14.20", nil) { 14.1 + 0.1 * sin($0 / 9) },
            ],
            windowMinutes: 5
        ),
    ]

    private static let seconds = 300

    private static func engineSpeed(_ second: Double) -> Double {
        let idle = 780 + 40 * sin(second / 3)
        guard (120.0...200.0).contains(second) else { return idle }
        return idle + 1600 * sin((second - 120) * Double.pi / 80)
    }

    private static func value(_ id: String, _ name: String, _ unit: String, _ newest: String, _ stats: LiveShown.Stats?, _ reading: (Double) -> Double) -> LiveShown.Value {
        let read = (0..<seconds).map { reading(Double($0)) }
        let low = read.min() ?? 0
        let high = read.max() ?? 0
        let trace = read.enumerated().map { index, value in
            LiveShown.TracePoint(x: Double(index) / Double(seconds - 1), y: high > low ? (value - low) / (high - low) : 0.5)
        }
        return LiveShown.Value(id: id, name: name, unit: unit, newest: newest, stats: stats, trace: trace)
    }
}
