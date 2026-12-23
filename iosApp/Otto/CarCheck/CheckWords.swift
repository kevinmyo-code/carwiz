import Foundation

struct CheckHeadlineText {
    let word: String
    let line: String
}

enum CheckWords {
    static func reason(_ reason: CheckShown.Reason) -> String {
        switch reason {
        case .buying: Words.checkBuying
        case .friend, .other: Words.checkHelping
        }
    }

    static func trouble(_ trouble: CheckShown.Trouble) -> String {
        switch trouble {
        case .notAVin: Words.vinInvalid
        case let .ownCar(_, name): Words.checkOwnCar(name)
        }
    }

    static func headline(_ headline: CheckShown.Headline) -> CheckHeadlineText {
        switch headline {
        case .vinsDiffer:
            return CheckHeadlineText(word: Words.checkVinsDiffer, line: Words.checkVinsDifferLine)
        case let .permanentCodes(codes):
            return CheckHeadlineText(word: Words.checkPermanent, line: Words.checkPermanentLine(codes))
        case .justCleared:
            return CheckHeadlineText(word: Words.checkJustCleared, line: Words.checkClearedLine)
        case let .clearedDistance(driven):
            let unbroken = distance(driven).replacingOccurrences(of: " ", with: "\u{00A0}")
            return CheckHeadlineText(word: Words.checkClearedDistance(unbroken), line: Words.checkClearedLine)
        case let .clearedDrives(drives):
            return CheckHeadlineText(word: Words.checkClearedDrives(drives), line: Words.checkClearedLine)
        case let .activeCodes(count, buying):
            return CheckHeadlineText(word: Words.checkActive(count), line: buying ? Words.checkActiveBuying : Words.checkActiveHelping)
        case let .pendingCodes(count):
            return CheckHeadlineText(word: Words.checkPending(count), line: Words.checkPendingLine)
        case .codesNotRead:
            return CheckHeadlineText(word: Words.homeCodesNotRead, line: Words.checkCodesNotReadLine)
        case let .vinUnknown(typed):
            return CheckHeadlineText(word: Words.checkVinUnknown, line: typed ? Words.checkVinUnknownTyped : Words.checkVinUnknownRead)
        case .lookupFailed:
            return CheckHeadlineText(word: Words.checkLookupFailed, line: Words.checkLookupFailedLine)
        case let .recalls(count, cars):
            return CheckHeadlineText(word: Words.checkRecalls(count), line: Words.checkRecallsLine(count, cars))
        case let .stillLooking(car):
            return CheckHeadlineText(word: Words.checkLooking, line: Words.checkLookingLine(car))
        case let .nothingFound(soFar):
            return CheckHeadlineText(word: Words.checkNothing, line: nothingFound(soFar))
        }
    }

    static func vinLines(_ decoded: CheckShown.Decoded) -> [BuildLine] {
        let build = decoded.build
        let rows: [(label: String, value: String?)] = [
            (Words.detailEngine, build.engine.map { BuildWords.engine($0, kind: build.engineKind) }),
            (Words.checkTrim, decoded.trim),
            (Words.buildGearbox, build.gearbox.map { BuildWords.gearbox($0, speeds: build.speeds) }),
            (Words.buildDrive, build.drive.map(BuildWords.drive)),
            (Words.buildPlant, build.plant),
        ]
        return rows.compactMap { row in
            row.value.map { BuildLine(label: row.label, value: $0) }
        }
    }

    static func codesNow(_ codes: [CheckShown.FoundCode]?) -> String {
        guard let codes else { return Words.shareScanNotRead }
        return codes.isEmpty ? Words.checkNoCodes : String(codes.count)
    }

    static func selfChecks(_ checks: CheckShown.SelfChecks) -> String {
        if checks.supported == 0 {
            return Words.checkSelfChecksNone
        }
        return checks.unfinished == 0 ? Words.checkSelfChecksDone : Words.checkSelfChecksLeft(checks.unfinished, checks.supported)
    }

    static func sinceClear(_ since: CheckShown.SinceClear) -> String {
        switch since {
        case .notRead:
            return Words.shareScanNotRead
        case let .driven(driven, atLeast):
            return ago(distance(driven), atLeast: atLeast)
        case let .drives(drives, atLeast):
            return ago(Words.checkDrives(drives), atLeast: atLeast)
        }
    }

    static func mileage(_ mileage: CheckShown.Mileage) -> String {
        switch mileage {
        case let .read(driven): distance(driven)
        case .notReported: Words.checkMileageMissing
        case .notRead: Words.shareScanNotRead
        }
    }

    static func vinNote(_ note: CheckShown.VinNote) -> String {
        switch note {
        case .matches: Words.checkVinMatches
        case .differs: Words.checkVinDiffers
        case .notRead: Words.shareScanNotRead
        }
    }

    static func complaints(_ count: Int) -> String {
        Words.checkComplaints(count, count)
    }

    static func record(_ site: CheckShown.SiteName) -> String {
        switch site {
        case .recallsOnThisCar: Words.checkSiteRecalls
        case .theftAndSalvage: Words.checkSiteTheft
        case .titleHistory: Words.checkSiteTitle
        }
    }

    static func site(_ site: CheckShown.SiteName) -> String {
        switch site {
        case .recallsOnThisCar: Words.checkSiteRecallsLine
        case .theftAndSalvage: Words.checkSiteTheftLine
        case .titleHistory: Words.checkSiteTitleLine
        }
    }

    private static func nothingFound(_ soFar: CheckShown.SoFar) -> String {
        switch soFar {
        case .readBuying: Words.checkNothingReadBuying
        case .readHelping: Words.checkNothingReadHelping
        case .partlyRead: Words.checkNothingPartlyRead
        case .vinOnly: Words.checkNothingVin
        case .partlyVin: Words.checkNothingPartlyVin
        }
    }

    private static func distance(_ driven: CheckShown.Distance) -> String {
        Words.odometerReading(driven.distance, driven.symbol)
    }

    private static func ago(_ span: String, atLeast: Bool) -> String {
        atLeast ? Words.checkOverAgo(span) : Words.checkAgo(span)
    }
}
