import SwiftUI

struct ReadingsSection: View {
    let scan: LastScan

    var body: some View {
        Block(head: Words.lastScanReadings, spacing: 0) {
            if let monitors = scan.monitors {
                ForEach(Array(monitors.rows.enumerated()), id: \.element.id) { index, row in
                    MonitorLine(name: ReadingsWords.monitor(row.monitor), ready: row.ready, ruled: index > 0)
                }
            } else {
                OttoText(Words.readinessFailed, .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }
}

private struct MonitorLine: View {
    let name: String
    let ready: Bool
    let ruled: Bool

    var body: some View {
        VStack(spacing: 0) {
            if ruled {
                RowRule()
            }
            HStack {
                OttoText(name, .body)
                Spacer(minLength: OttoSpace.near)
                OttoText(ready ? Words.monitorComplete : Words.monitorIncomplete, .label, color: ready ? OttoColors.muted : OttoColors.ink)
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
        "Misfire": Words.monitorMisfire,
        "FuelSystem": Words.monitorFuelSystem,
        "Components": Words.monitorComponents,
        "Catalyst": Words.monitorCatalyst,
        "HeatedCatalyst": Words.monitorHeatedCatalyst,
        "EvaporativeSystem": Words.monitorEvaporativeSystem,
        "SecondaryAirSystem": Words.monitorSecondaryAir,
        "OxygenSensor": Words.monitorOxygenSensor,
        "OxygenSensorHeater": Words.monitorOxygenSensorHeater,
        "EgrSystem": Words.monitorEgr,
        "NmhcCatalyst": Words.monitorNmhcCatalyst,
        "NoxAftertreatment": Words.monitorNox,
        "BoostPressure": Words.monitorBoostPressure,
        "ExhaustGasSensor": Words.monitorExhaustGasSensor,
        "ParticulateFilter": Words.monitorParticulateFilter,
        "EgrVvtSystem": Words.monitorEgrVvt,
    ]
}
