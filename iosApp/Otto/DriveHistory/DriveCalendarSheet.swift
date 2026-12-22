import SwiftUI

struct DriveCalendarSheet: View {
    let picked: DateComponents
    let calendar: (DateComponents) -> DriveHistoryShown.CalendarMonth?
    let onPick: (DriveHistoryShown.CalendarDay) -> Void
    let onDismiss: () -> Void

    @State private var month: DateComponents?

    var body: some View {
        Sheet(title: DriveWords.pickDay, onDismiss: onDismiss) {
            if let shown = calendar(month ?? DateComponents(year: picked.year, month: picked.month, day: 1)) {
                MonthBar(calendar: shown, onMonth: { month = $0 })
                VStack(spacing: OttoSpace.tight) {
                    WeekdayRow()
                    ForEach(Array(shown.weeks.enumerated()), id: \.offset) { _, week in
                        WeekRow(week: week, onPick: onPick)
                    }
                }
            }
        } buttons: {
            TonalButton(text: Words.close, action: onDismiss)
        }
    }
}

private struct MonthBar: View {
    let calendar: DriveHistoryShown.CalendarMonth
    let onMonth: (DateComponents) -> Void

    var body: some View {
        HStack(spacing: 0) {
            arrow(earlier: true, enabled: calendar.earlier)
            OttoText(DriveWords.month(calendar.month), .heading)
                .frame(maxWidth: .infinity)
                .accessibilityAddTraits(.isHeader)
            arrow(earlier: false, enabled: calendar.later)
        }
    }

    private func arrow(earlier: Bool, enabled: Bool) -> some View {
        Button(action: { onMonth(moved(by: earlier ? -1 : 1)) }) {
            Punched(icon: .next)
                .rotationEffect(.degrees(earlier ? 180 : 0))
                .foregroundStyle(enabled ? OttoColors.ink : OttoColors.line)
                .frame(width: OttoSize.touch, height: OttoSize.touch)
        }
        .disabled(!enabled)
        .accessibilityLabel(earlier ? DriveWords.earlierMonth : DriveWords.laterMonth)
    }

    private func moved(by months: Int) -> DateComponents {
        let first = DriveWords.date(calendar.month)
        guard let next = Calendar.gregorian.date(byAdding: .month, value: months, to: first) else {
            preconditionFailure("no month \(months) from \(calendar.month)")
        }
        return Calendar.gregorian.dateComponents([.year, .month, .day], from: next)
    }
}

private struct WeekdayRow: View {
    var body: some View {
        HStack(spacing: 0) {
            ForEach(Array(weekdays.enumerated()), id: \.offset) { _, name in
                OttoText(name, .small, color: OttoColors.muted)
                    .oneLine()
                    .frame(maxWidth: .infinity)
            }
        }
        .accessibilityHidden(true)
    }

    private var weekdays: [String] {
        let calendar = Calendar.current
        let names = calendar.shortStandaloneWeekdaySymbols
        let first = calendar.firstWeekday - 1
        return Array(names[first...] + names[..<first])
    }
}

private struct WeekRow: View {
    let week: [DriveHistoryShown.Cell]
    let onPick: (DriveHistoryShown.CalendarDay) -> Void

    var body: some View {
        HStack(spacing: 0) {
            ForEach(Array(week.enumerated()), id: \.offset) { _, cell in
                Group {
                    switch cell {
                    case .blank:
                        Color.clear
                    case let .day(day):
                        DayCell(day: day, onPick: onPick)
                    }
                }
                .frame(maxWidth: .infinity)
                .aspectRatio(1, contentMode: .fit)
            }
        }
    }
}

private struct DayCell: View {
    let day: DriveHistoryShown.CalendarDay
    let onPick: (DriveHistoryShown.CalendarDay) -> Void

    var body: some View {
        Button(action: { onPick(day) }) {
            OttoText("\(day.number)", day.hasDrives ? .heading : .body, color: ink)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(day.picked ? OttoColors.ink : Color.clear, in: Circle())
                .padding(OttoSpace.lines)
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .disabled(!day.hasDrives)
        .accessibilityLabel(DriveWords.dayAndDate(day.date))
        .accessibilityAddTraits(day.picked ? .isSelected : [])
    }

    private var ink: Color {
        if day.picked {
            return OttoColors.onInk
        }
        return day.hasDrives ? OttoColors.ink : OttoColors.line
    }
}
