import CoreGraphics
import Foundation
import OttoShared

enum DriveHistoryShown {
    case loading
    case noDrives
    case day(Day)

    struct Day {
        let date: DateComponents
        let drives: [Drive]
        let readings: [Reading]
        let average: Figure?
        let chart: Chart?
        let unreadable: Int
        let distanceSymbol: String
    }

    struct Reading: Identifiable {
        let id: String
        let name: String
        let picked: Bool
        let source: ReadingChipView?
    }

    struct Figure {
        let value: String
        let unit: String
    }

    struct Chart {
        let lines: [[CGPoint]]
        let marks: [Double]
        let ticks: [Date]
    }

    struct Drive: Identifiable {
        let id: String
        let started: Date
        let ended: Date
        let minutes: Int
        let distance: Int
        let codesSet: [CodeSet]
    }

    struct CodeSet: Identifiable {
        let code: String
        let at: Date

        var id: String { "\(code)-\(at.timeIntervalSince1970)" }
    }

    struct CalendarMonth {
        let month: DateComponents
        let weeks: [[Cell]]
        let earlier: Bool
        let later: Bool
    }

    enum Cell {
        case blank
        case day(CalendarDay)
    }

    struct CalendarDay {
        let date: DateComponents
        let number: Int
        let hasDrives: Bool
        let picked: Bool
        let source: CalendarDayView?
    }
}

extension DriveHistoryShown {
    init(page: DriveHistoryPageView) {
        if let day = page.day {
            self = .day(Day(view: day))
        } else {
            self = page.loading ? .loading : .noDrives
        }
    }
}

extension DriveHistoryShown.Day {
    init(view: DriveDayView) {
        date = DateComponents(year: Int(view.year), month: Int(view.month), day: Int(view.dayOfMonth))
        drives = view.drives.map(DriveHistoryShown.Drive.init(view:))
        readings = view.readings.map { DriveHistoryShown.Reading(id: $0.key, name: $0.name, picked: $0.picked, source: $0) }
        average = view.average.map { DriveHistoryShown.Figure(value: $0.value, unit: $0.unit) }
        chart = view.chart.map(DriveHistoryShown.Chart.init(view:))
        unreadable = Int(view.unreadable)
        distanceSymbol = view.distanceSymbol
    }
}

extension DriveHistoryShown.Chart {
    init(view: DriveChartView) {
        lines = view.lines.map { line in line.map { CGPoint(x: $0.x, y: $0.y) } }
        marks = view.marks.map(\.doubleValue)
        ticks = view.tickSeconds.map { Date(timeIntervalSince1970: $0.doubleValue) }
    }
}

extension DriveHistoryShown.Drive {
    init(view: DriveRowView) {
        id = view.key
        started = Date(timeIntervalSince1970: view.startedSeconds)
        ended = Date(timeIntervalSince1970: view.endedSeconds)
        minutes = Int(view.minutes)
        distance = Int(view.distance)
        codesSet = view.codesSet.map { DriveHistoryShown.CodeSet(code: $0.code, at: Date(timeIntervalSince1970: $0.atSeconds)) }
    }
}

extension DriveHistoryShown.CalendarMonth {
    init(view: DriveCalendarView) {
        month = DateComponents(year: Int(view.year), month: Int(view.month), day: 1)
        weeks = view.weeks.map { week in week.map(DriveHistoryShown.CalendarMonth.cell) }
        earlier = view.earlier
        later = view.later
    }

    private static func cell(_ cell: CalendarCellView) -> DriveHistoryShown.Cell {
        guard let day = cell as? CalendarDayView else { return .blank }
        return .day(DriveHistoryShown.CalendarDay(date: DateComponents(year: Int(day.year), month: Int(day.month), day: Int(day.dayOfMonth)), number: Int(day.dayOfMonth), hasDrives: day.hasDrives, picked: day.picked, source: day))
    }
}
