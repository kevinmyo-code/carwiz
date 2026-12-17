import SwiftUI

struct ReadingsSection: View {
    let scan: LastScan

    var body: some View {
        TitledSection(title: "Last scan readings") {
            if let monitors = scan.monitors {
                ForEach(monitors.rows) { row in
                    MonitorLine(name: ReadingsWords.monitor(row.monitor), ready: row.ready)
                }
            } else {
                OttoText("Could not read the readiness monitors. Scan again.", .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }
}

private struct MonitorLine: View {
    let name: String
    let ready: Bool

    var body: some View {
        VStack(spacing: 0) {
            Rectangle().fill(OttoColors.quiet).frame(height: OttoStroke.rule)
            HStack {
                OttoText(name, .body)
                Spacer(minLength: OttoSpace.near)
                OttoText(ready ? "Ready" : "Not ready", .label, color: ready ? OttoColors.muted : OttoColors.ink)
            }
            .padding(.vertical, OttoSpace.row)
            .accessibilityElement(children: .combine)
        }
    }
}

enum ReadingsWords {
    static func monitor(_ key: String) -> String {
        guard let name = monitors[key] else {
            preconditionFailure("no words for the monitor \(key)")
        }
        return name
    }

    private static let monitors = [
        "Misfire": "Misfire",
        "FuelSystem": "Fuel system",
        "Components": "Components",
        "Catalyst": "Catalyst",
        "HeatedCatalyst": "Heated catalyst",
        "EvaporativeSystem": "Evaporative system",
        "SecondaryAirSystem": "Secondary air",
        "OxygenSensor": "Oxygen sensor",
        "OxygenSensorHeater": "Oxygen sensor heater",
        "EgrSystem": "EGR system",
        "NmhcCatalyst": "NMHC catalyst",
        "NoxAftertreatment": "NOx aftertreatment",
        "BoostPressure": "Boost pressure",
        "ExhaustGasSensor": "Exhaust gas sensor",
        "ParticulateFilter": "Particulate filter",
        "EgrVvtSystem": "EGR and VVT system",
    ]
}
