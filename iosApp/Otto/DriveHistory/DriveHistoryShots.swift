import CoreGraphics
import Foundation

extension DriveHistoryShown {
    static let screenshots: [String: DriveHistoryShown] = [
        "drive-history": .day(fixedDay),
        "drive-history-calendar": .day(fixedDay),
        "drive-history-empty": .noDrives,
    ]

    private static let fixedDate = DateComponents(year: 2026, month: 12, day: 17)
    private static let daysWithDrives: Set<Int> = [3, 8, 9, 15, 16, 17]
    private static let gap = 0.04

    private static let fixedDrives = [
        fixedDrive(hour: 7, minute: 58, minutes: 23, distance: 9, codesSet: []),
        fixedDrive(hour: 12, minute: 10, minutes: 22, distance: 8, codesSet: [CodeSet(code: "P0171", at: at(hour: 12, minute: 24))]),
        fixedDrive(hour: 17, minute: 45, minutes: 27, distance: 11, codesSet: []),
    ]

    private static let fixedDay = Day(
        date: fixedDate,
        drives: fixedDrives,
        readings: ["Long term fuel trim bank 1", "Coolant temperature", "Vehicle speed", "Control module voltage"].enumerated().map { index, name in
            Reading(id: name, name: name, picked: index == 0, source: nil)
        },
        average: Figure(value: "+6.3", unit: "%"),
        chart: fixedChart,
        unreadable: 0,
        distanceSymbol: "mi"
    )

    static var fixedCalendar: CalendarMonth {
        let calendar = Calendar.current
        let first = DriveWords.date(DateComponents(year: 2026, month: 12, day: 1))
        let lead = (calendar.component(.weekday, from: first) - calendar.firstWeekday + 7) % 7
        let cells = Array(repeating: Cell.blank, count: lead) + (1 ... 31).map { number in
            Cell.day(CalendarDay(date: DateComponents(year: 2026, month: 12, day: number), number: number, hasDrives: daysWithDrives.contains(number), picked: number == 17, source: nil))
        }
        let padded = cells + Array(repeating: Cell.blank, count: (7 - cells.count % 7) % 7)
        let weeks = stride(from: 0, to: padded.count, by: 7).map { Array(padded[$0 ..< $0 + 7]) }
        return CalendarMonth(month: DateComponents(year: 2026, month: 12, day: 1), weeks: weeks, earlier: true, later: false)
    }

    private static var fixedChart: Chart {
        let total = Double(fixedDrives.map(\.minutes).reduce(0, +))
        let share = 1 - gap * Double(fixedDrives.count - 1)
        var start = 0.0
        let lines = zip(fixedDrives, [2.0, 8.0, 9.0]).map { drive, trimFrom -> [CGPoint] in
            let width = share * Double(drive.minutes) / total
            let sweeps = drive.minutes * 6
            let line = (0 ... sweeps).map { sweep in
                let trim = trimFrom + sin(Double(sweep) / 14) * 1.5 + sin(Double(sweep) * 1.7) * 0.4
                return CGPoint(x: start + width * Double(sweep) / Double(sweeps), y: (trim + 1) / 13)
            }
            start += width + gap
            return line
        }
        let second = share * Double(fixedDrives[0].minutes) / total + gap
        let mark = second + share * 14 / total
        return Chart(lines: lines, marks: [mark], ticks: [at(hour: 7, minute: 58), at(hour: 12, minute: 10), at(hour: 18, minute: 12)])
    }

    private static func fixedDrive(hour: Int, minute: Int, minutes: Int, distance: Int, codesSet: [CodeSet]) -> Drive {
        let started = at(hour: hour, minute: minute)
        return Drive(id: "\(hour)\(minute)", started: started, ended: started.addingTimeInterval(Double(minutes) * 60), minutes: minutes, distance: distance, codesSet: codesSet)
    }

    private static func at(hour: Int, minute: Int) -> Date {
        DriveWords.date(DateComponents(year: 2026, month: 12, day: 17, hour: hour, minute: minute))
    }
}
