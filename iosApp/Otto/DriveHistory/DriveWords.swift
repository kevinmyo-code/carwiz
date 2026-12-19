import Foundation

enum DriveWords {
    static let title = "Drive history"
    static let line = "What Otto recorded on each drive"
    static let empty = "No drives yet. Otto records readings while the adapter is connected on a drive."
    static let pickDay = "Pick a day"
    static let earlierMonth = "Earlier month"
    static let laterMonth = "Later month"
    static let codeSetLegend = "Code set"

    static func date(_ parts: DateComponents) -> Date {
        guard let date = Calendar.current.date(from: parts) else {
            preconditionFailure("no date for \(parts)")
        }
        return date
    }

    static func dayAndDate(_ parts: DateComponents) -> String {
        date(parts).formatted(.dateTime.weekday(.wide).day().month(.wide))
    }

    static func dayHead(_ parts: DateComponents, drives: Int) -> String {
        let weekday = date(parts).formatted(.dateTime.weekday(.wide))
        return drives == 1 ? "\(weekday), 1 drive" : "\(weekday), \(drives) drives"
    }

    static func monthAndDay(_ parts: DateComponents) -> String {
        date(parts).formatted(.dateTime.month(.abbreviated).day())
    }

    static func month(_ parts: DateComponents) -> String {
        date(parts).formatted(.dateTime.month(.wide).year())
    }

    static func clock(_ at: Date) -> String {
        at.formatted(date: .omitted, time: .shortened)
    }

    static func average(_ unit: String) -> String {
        "\(unit) average"
    }

    static func times(_ drive: DriveHistoryShown.Drive) -> String {
        "\(clock(drive.started)) to \(clock(drive.ended))"
    }

    static func length(_ drive: DriveHistoryShown.Drive, symbol: String) -> String {
        "\(drive.minutes) min, \(drive.distance) \(symbol)"
    }

    static func codeSet(_ set: DriveHistoryShown.CodeSet) -> String {
        "\(set.code) set at \(clock(set.at))"
    }

    static func unreadable(_ count: Int) -> String {
        count == 1 ? "1 drive could not be read." : "\(count) drives could not be read."
    }
}
