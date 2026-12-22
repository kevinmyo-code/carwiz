import Foundation

enum ShareScanWords {
    static func moment(_ date: Date) -> String {
        date.formatted(date: .abbreviated, time: .shortened)
    }

    static func mileage(_ odometer: SharedScan.Odometer, symbol: String) -> String {
        let distance = CarLogWords.distance(odometer.distance, symbol)
        let day = CarLogWords.day(odometer.read)
        switch odometer.source {
        case .car: return Words.shareScanMilesCar(distance, day)
        case .told: return Words.shareScanMilesTold(distance, day)
        case .estimated: return Words.shareScanMilesEstimated(distance, day)
        }
    }

    static func light(_ readiness: SharedScan.Readiness?) -> String {
        guard let readiness else { return Words.shareScanNotRead }
        return readiness.lightOn ? Words.shareScanLightOn : Words.shareScanLightOff
    }

    static func failure(_ failure: CarCodes.Failure) -> String {
        let kind = CodesWords.tag(failure.kind).lowercased()
        return failure.noAnswer ? Words.shareScanCodesNoAnswer(kind) : Words.shareScanCodesNotRead(kind)
    }

    static func bmwMeaning(_ meaning: BmwCodes.Meaning) -> String {
        switch meaning {
        case .listed: BmwCodesWords.meaning(meaning)
        case .unlisted: Words.shareScanBmwUnlisted
        }
    }

    static func bmwProblem(_ problem: BmwCodes.Problem) -> String {
        switch problem {
        case .adapterCannotAddress, .dmeSilent, .dmeRefused: BmwCodesWords.problem(problem)
        case .notRead: Words.shareScanBmwNotRead
        }
    }

    static func figure(_ row: CodeFrame.Row) -> String {
        guard let figure = row.figure else { return Words.shareScanNotRead }
        return row.unit.isEmpty ? figure : "\(figure) \(row.unit)"
    }

    static func fileName(_ car: String) -> String {
        Words.shareScanPdfName(ShareHistoryWords.safeName(car))
    }
}
