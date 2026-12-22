import Foundation

enum DriveWords {
    static let title = Words.driveHistory
    static let line = Words.driveHistoryLine
    static let empty = Words.driveHistoryEmpty
    static let pickDay = Words.driveHistoryPickDay
    static let earlierMonth = Words.driveHistoryEarlierMonth
    static let laterMonth = Words.driveHistoryLaterMonth
    static let codeSetLegend = Words.driveHistoryCodeSet

    static func date(_ parts: DateComponents) -> Date {
        guard let date = Calendar.gregorian.date(from: parts) else {
            preconditionFailure("no date for \(parts)")
        }
        return date
    }

    static func dayAndDate(_ parts: DateComponents) -> String {
        date(parts).formatted(.dateTime.weekday(.wide).day().month(.wide))
    }

    static func dayHead(_ parts: DateComponents, drives: Int) -> String {
        let weekday = date(parts).formatted(.dateTime.weekday(.wide))
        return Words.driveHistoryDay(weekday, drives)
    }

    static func monthAndDay(_ parts: DateComponents) -> String {
        monthAndDay(date(parts))
    }

    static func monthAndDay(_ date: Date) -> String {
        date.formatted(.dateTime.month(.abbreviated).day())
    }

    static func month(_ parts: DateComponents) -> String {
        date(parts).formatted(.dateTime.month(.wide).year())
    }

    static func clock(_ at: Date) -> String {
        at.formatted(date: .omitted, time: .shortened)
    }

    static func average(_ unit: String) -> String {
        Words.driveHistoryAverage(unit)
    }

    static func times(_ drive: DriveHistoryShown.Drive) -> String {
        Words.driveTimes(clock(drive.started), clock(drive.ended))
    }

    static func length(_ drive: DriveHistoryShown.Drive, symbol: String) -> String {
        Words.driveLength(drive.minutes, drive.distance, symbol)
    }

    static func codeSet(_ set: DriveHistoryShown.CodeSet) -> String {
        Words.driveCodeSet(set.code, clock(set.at))
    }

    static func unreadable(_ count: Int) -> String {
        Words.driveHistoryUnreadable(count)
    }
}
