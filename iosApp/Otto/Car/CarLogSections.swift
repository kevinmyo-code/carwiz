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
    let due: [DueService]
    let onAdd: () -> Void

    var body: some View {
        Block(head: "Maintenance", spacing: 0) {
            if log.isEmpty {
                OttoText("No entries yet. Tell Otto on a call when a service is done, and it lands here.", .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.vertical, OttoSpace.tight)
            }
            ForEach(Array(due.enumerated()), id: \.element.id) { index, item in
                LogRow(ruled: index > 0) {
                    VStack(alignment: .leading, spacing: OttoSpace.tight) {
                        OttoText(CarLogWords.dueItem(item.item), .heading)
                        OttoText(CarLogWords.dueLine(item), .small, color: item.state == .notDue ? OttoColors.muted : OttoColors.fault)
                    }
                    Spacer(minLength: OttoSpace.near)
                    switch item.state {
                    case .overdue:
                        Chip(text: "Overdue", tone: .overdue)
                    case .dueSoon:
                        Chip(text: "Due", tone: .alert)
                    case .notDue:
                        EmptyView()
                    }
                }
            }
            MaintenanceRows(log: log, ruleFirst: !due.isEmpty)
            TonalButton(text: "Add a logbook entry", action: onAdd)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSpace.tight)
        }
    }
}

struct MaintenanceRows: View {
    let log: [LoggedService]
    var ruleFirst = false

    var body: some View {
        ForEach(Array(log.enumerated()), id: \.element.id) { index, entry in
            LogRow(ruled: index > 0 || ruleFirst) {
                VStack(alignment: .leading, spacing: OttoSpace.tight) {
                    OttoText(CarLogWords.done(entry.done), .label, color: OttoColors.muted)
                    OttoText(CarLogWords.work(entry.work), .heading)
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

    static func work(_ work: LoggedService.Work) -> String {
        switch work {
        case let .listed(key):
            return item(key)
        case let .described(text):
            return text
        }
    }

    static func dueItem(_ key: String) -> String {
        key == "BrakePads" ? "Brake pad check" : item(key)
    }

    static func dueLine(_ due: DueService) -> String {
        let parts = [due.distance.map { "\(AboutCarWords.distance($0)) \(due.symbol)" }, span(days: due.days, months: due.months)].compactMap { $0 }
        switch due.state {
        case .overdue:
            return "Overdue by about \(parts.joined(separator: " and "))"
        case .dueSoon, .notDue:
            return "Due in about \(parts.joined(separator: " or "))"
        }
    }

    private static func span(days: Int?, months: Int?) -> String? {
        if let days {
            return days == 1 ? "1 day" : "\(days) days"
        }
        return months.map { $0 == 1 ? "1 month" : "\($0) months" }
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
