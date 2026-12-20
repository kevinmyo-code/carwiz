import SwiftUI

struct HistorySection: View {
    let history: [CodeSighting]

    var body: some View {
        Block(head: Words.history, spacing: 0) {
            ForEach(Array(history.enumerated()), id: \.element.id) { index, sighting in
                LogRow(ruled: index > 0) {
                    VStack(alignment: .leading, spacing: OttoSpace.tight) {
                        HStack(alignment: .firstTextBaseline) {
                            OttoText(sighting.code, .code)
                            Spacer(minLength: OttoSpace.near)
                            OttoText(CarLogWords.day(sighting.lastSeen), .small, color: OttoColors.muted)
                                .accessibilityLabel("Last seen \(CarLogWords.day(sighting.lastSeen))")
                        }
                        OttoText(sighting.meaning, .body, color: OttoColors.muted)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
            }
        }
    }
}

struct MaintenanceSection: View {
    let maintenance: Maintenance
    let odometer: AboutCar.Odometer?
    let onOpen: () -> Void

    var body: some View {
        Block(head: Words.maintenance, spacing: 0) {
            if maintenance.log.isEmpty {
                OttoText(MaintenanceWords.carEmpty, .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.vertical, OttoSpace.tight)
            }
            ForEach(Array(due.enumerated()), id: \.element.id) { index, item in
                DueRow(due: item, ruled: index > 0)
            }
            ListRow(ruled: !due.isEmpty, action: onOpen) {
                VStack(alignment: .leading, spacing: OttoSpace.lines) {
                    OttoText(Words.maintenanceAndLogbook, .heading)
                    OttoText(MaintenanceWords.odometerRow(odometer), .small, color: OttoColors.muted)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Punched(icon: .next, size: OttoSize.chevron)
                    .foregroundStyle(OttoColors.muted)
            }
        }
    }

    private var due: ArraySlice<DueService> {
        maintenance.due.prefix(MaintenanceSection.dueRows)
    }

    private static let dueRows = 3
}

struct DueTick {
    let ticked: Bool
    let onTick: () -> Void
}

struct DueRow: View {
    let name: String
    let line: String
    let state: DueService.State?
    let ruled: Bool
    var tick: DueTick?

    var body: some View {
        if let tick {
            VStack(spacing: 0) {
                if ruled {
                    RowRule()
                }
                HStack(spacing: 0) {
                    TickBox(ticked: tick.ticked, label: MaintenanceWords.markDone(name), onTick: tick.onTick)
                    summary
                        .accessibilityElement(children: .combine)
                }
                .padding(.vertical, OttoSpace.near)
            }
        } else {
            LogRow(ruled: ruled) {
                summary
            }
        }
    }

    private var summary: some View {
        HStack(spacing: OttoSpace.row) {
            VStack(alignment: .leading, spacing: OttoSpace.tight) {
                OttoText(name, .heading)
                OttoText(line, .small, color: lineColor)
            }
            Spacer(minLength: OttoSpace.near)
            switch state {
            case .overdue?:
                Chip(text: Words.serviceChipOverdue, tone: .overdue)
            case .dueSoon?:
                Chip(text: Words.serviceChipDue, tone: .alert)
            case .notDue?, .milesNotKnown?, nil:
                EmptyView()
            }
        }
    }

    private var lineColor: Color {
        switch state {
        case .overdue?, .dueSoon?:
            OttoColors.fault
        case .notDue?, .milesNotKnown?, nil:
            OttoColors.muted
        }
    }
}

extension DueRow {
    init(due: DueService, ruled: Bool, tick: DueTick? = nil) {
        self.init(name: CarLogWords.dueItem(due.item), line: CarLogWords.dueLine(due), state: due.state, ruled: ruled, tick: tick)
    }

    init(noRecord item: String, ruled: Bool, tick: DueTick? = nil) {
        self.init(name: CarLogWords.dueItem(item), line: MaintenanceWords.noRecord, state: nil, ruled: ruled, tick: tick)
    }
}

struct MaintenanceRows: View {
    let log: [LoggedService]

    var body: some View {
        ForEach(Array(log.enumerated()), id: \.element.id) { index, entry in
            LogRow(ruled: index > 0) {
                LogLine(entry: entry)
            }
        }
    }
}

struct LogLine: View {
    let entry: LoggedService

    var body: some View {
        HStack(spacing: OttoSpace.row) {
            VStack(alignment: .leading, spacing: OttoSpace.tight) {
                OttoText(CarLogWords.done(entry.done), .label, color: OttoColors.muted)
                OttoText(CarLogWords.work(entry.work), .heading)
            }
            Spacer(minLength: OttoSpace.near)
            if let distance = entry.distance {
                OttoText(CarLogWords.distance(distance, entry.symbol), .code)
            }
        }
    }
}

struct LogRow<Content: View>: View {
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
        case .on:
            return day(done.day)
        case let .about(roughly):
            return Words.maintenanceAbout(roughly.formatted(.dateTime.month(.abbreviated).year()))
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

    static func distance(_ distance: Int, _ symbol: String) -> String {
        "\(AboutCarWords.distance(distance)) \(symbol)"
    }

    static func dueItem(_ key: String) -> String {
        key == "BrakePads" ? Words.serviceBrakeCheck : item(key)
    }

    static func dueLine(_ due: DueService) -> String {
        let parts = [due.distance.map { distance($0, due.symbol) }, span(days: due.days, months: due.months)].compactMap { $0 }
        switch due.state {
        case .overdue:
            return Words.serviceOverdueBy(parts.joined(separator: " and "))
        case .dueSoon, .notDue:
            return Words.serviceDueIn(parts.joined(separator: " or "))
        case .milesNotKnown:
            return MaintenanceWords.milesNotKnown
        }
    }

    private static func span(days: Int?, months: Int?) -> String? {
        if let days {
            return Words.serviceDays(days)
        }
        return months.map { Words.serviceMonths($0) }
    }

    private static let items = [
        "OilChange": Words.serviceOilChange,
        "TireRotation": Words.serviceTireRotation,
        "BrakePads": Words.serviceBrakePads,
    ]
}
