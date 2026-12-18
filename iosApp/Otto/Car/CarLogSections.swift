import SwiftUI

struct HistorySection: View {
    let history: [CodeSighting]

    var body: some View {
        Block(head: "History", spacing: 0) {
            ForEach(Array(history.enumerated()), id: \.element.id) { index, sighting in
                LogRow(ruled: index > 0) {
                    VStack(alignment: .leading, spacing: OttoSpace.tight) {
                        HStack(alignment: .firstTextBaseline) {
                            OttoText(sighting.code, .code)
                            Spacer(minLength: OttoSpace.near)
                            OttoText(CarLogWords.day(sighting.lastSeen), .small, color: OttoColors.muted)
                                .accessibilityLabel("Last seen \(CarLogWords.day(sighting.lastSeen))")
                        }
                        OttoText(sighting.meaning ?? CodesWords.unknownMeaning, .body, color: OttoColors.muted)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
            }
        }
    }
}

struct MaintenanceSection: View {
    let log: [LoggedService]

    var body: some View {
        Block(head: "Maintenance", spacing: 0) {
            MaintenanceRows(log: log, empty: "No entries yet. Tell Otto on a call when a service is done, and it lands here.")
        }
    }
}

struct MaintenanceRows: View {
    let log: [LoggedService]
    let empty: String

    var body: some View {
        if log.isEmpty {
            OttoText(empty, .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.vertical, OttoSpace.tight)
        }
        ForEach(Array(log.enumerated()), id: \.element.id) { index, entry in
            LogRow(ruled: index > 0) {
                VStack(alignment: .leading, spacing: OttoSpace.tight) {
                    OttoText(CarLogWords.done(entry.done), .label, color: OttoColors.muted)
                    OttoText(CarLogWords.item(entry.item), .heading)
                }
                Spacer(minLength: OttoSpace.near)
                if let distance = entry.distance {
                    OttoText("\(AboutCarWords.distance(distance)) \(entry.symbol)", .code)
                }
            }
        }
    }
}

private struct LogRow<Content: View>: View {
    let ruled: Bool
    @ViewBuilder let content: Content

    var body: some View {
        VStack(spacing: 0) {
            if ruled {
                RowRule()
            }
            HStack(spacing: OttoSpace.row) {
                content
            }
            .padding(.vertical, OttoSpace.row)
            .accessibilityElement(children: .combine)
        }
    }
}

enum CarLogWords {
    static func day(_ date: Date) -> String {
        date.formatted(date: .abbreviated, time: .omitted)
    }

    static func done(_ done: LoggedService.Done) -> String {
        switch done {
        case let .on(parts):
            guard let date = Calendar.current.date(from: parts) else {
                preconditionFailure("no date for \(parts)")
            }
            return day(date)
        case let .about(roughly):
            return "About \(roughly.formatted(.dateTime.month(.abbreviated).year()))"
        }
    }

    static func item(_ key: String) -> String {
        guard let name = items[key] else {
            preconditionFailure("no words for the service \(key)")
        }
        return name
    }

    private static let items = [
        "OilChange": "Oil change",
        "TireRotation": "Tire rotation",
        "BrakePads": "Brake pads",
        "CodesCleared": "Codes cleared",
        "CodesCameBack": "Codes cleared, some came back",
        "ClearUnconfirmed": "Codes clear sent, not confirmed",
    ]
}
