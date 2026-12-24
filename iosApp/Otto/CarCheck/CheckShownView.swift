import Foundation
import OttoShared

extension CheckShown {
    init(view: CarCheckView) {
        reason = CheckShown.named(view.reason)
        callLive = view.callLive
        entry = view.entry.map { Entry(text: $0.text, trouble: $0.trouble.map(CheckShown.trouble)) }
        step = CheckShown.step(view.step)
        found = view.found.map(Car.init(view:))
    }

    fileprivate static func named<Name: RawRepresentable>(_ key: String) -> Name where Name.RawValue == String {
        guard let name = Name(rawValue: key) else {
            preconditionFailure("no \(Name.self) named \(key)")
        }
        return name
    }

    private static func trouble(_ view: VinTroubleView) -> Trouble {
        if let own = view as? OwnCarVinView {
            return .ownCar(id: own.key, name: own.name)
        }
        guard view is NotAVinView else {
            preconditionFailure("no case for \(type(of: view))")
        }
        return .notAVin
    }

    private static func step(_ view: CheckStepView) -> Step {
        if let failed = view as? CheckReadFailedView {
            return .readFailed(problem: failed.problem)
        }
        if let last = view as? CheckLastInOwnCarView {
            return .lastInOwnCar(name: last.name)
        }
        if let own = view as? CheckReadOwnCarView {
            return .readOwnCar(id: own.key, name: own.name)
        }
        if view is CheckLookingUpView {
            return .lookingUp
        }
        if view is CheckReadingView {
            return .reading
        }
        if view is CheckNoneNamedView {
            return .noneNamed
        }
        if view is CheckNotFinishedView {
            return .notFinished
        }
        guard view is CheckWaitingView else {
            preconditionFailure("no case for \(type(of: view))")
        }
        return .waiting
    }

    fileprivate static func headline(_ view: CheckHeadlineView) -> Headline {
        if let permanent = view as? PermanentCodesHeadlineView {
            return .permanentCodes(permanent.codes)
        }
        if let cleared = view as? ClearedDistanceHeadlineView {
            return .clearedDistance(Distance(distance: Int(cleared.distance), symbol: cleared.symbol))
        }
        if let cleared = view as? ClearedDrivesHeadlineView {
            return .clearedDrives(Int(cleared.drives))
        }
        if let active = view as? ActiveCodesHeadlineView {
            return .activeCodes(Int(active.count), buying: active.buying)
        }
        if let pending = view as? PendingCodesHeadlineView {
            return .pendingCodes(Int(pending.count))
        }
        if let unknown = view as? VinUnknownHeadlineView {
            return .vinUnknown(typed: unknown.typed)
        }
        if let recalls = view as? RecallsHeadlineView {
            return .recalls(Int(recalls.recalls), cars: recalls.cars)
        }
        if let looking = view as? StillLookingHeadlineView {
            return .stillLooking(car: looking.car)
        }
        if let nothing = view as? NothingFoundHeadlineView {
            return .nothingFound(named(nothing.soFar))
        }
        if view is VinsDifferHeadlineView {
            return .vinsDiffer
        }
        if view is JustClearedHeadlineView {
            return .justCleared
        }
        if view is CodesNotReadHeadlineView {
            return .codesNotRead
        }
        guard view is LookupFailedHeadlineView else {
            preconditionFailure("no case for \(type(of: view))")
        }
        return .lookupFailed
    }

    fileprivate static func sinceClear(_ view: SinceClearView) -> SinceClear {
        if let driven = view as? DrivenSinceClearView {
            return .driven(Distance(view: driven.driven), atLeast: driven.atLeast)
        }
        if let drives = view as? DrivesSinceClearView {
            return .drives(Int(drives.drives), atLeast: drives.atLeast)
        }
        guard view is ClearNotReadView else {
            preconditionFailure("no case for \(type(of: view))")
        }
        return .notRead
    }

    fileprivate static func mileage(_ view: MileageView) -> Mileage {
        if let read = view as? MileageReadView {
            return .read(Distance(view: read.driven))
        }
        if view is MileageNotReportedView {
            return .notReported
        }
        guard view is MileageNotReadView else {
            preconditionFailure("no case for \(type(of: view))")
        }
        return .notRead
    }

    fileprivate static func meaning(_ view: FoundMeaningView) -> String {
        if let generic = view as? GenericFoundMeaningView {
            return CarCodes.meaning(generic.meaning)
        }
        guard let bmw = view as? BmwFoundMeaningView else {
            preconditionFailure("no case for \(type(of: view))")
        }
        return BmwCodesWords.meaning(BmwCodes.meaning(bmw.meaning))
    }

    fileprivate static func answer(_ view: CheckReportsView) -> Answer {
        if let found = view as? ReportsFoundView {
            return .found(recalls: Int(found.recalls), complaints: found.complaints.map { Complaints(part: $0.part, count: Int($0.count)) })
        }
        if let looking = view as? ReportsLookingView {
            return .looking(car: looking.car)
        }
        if view is ReportsNotListedView {
            return .notListed
        }
        guard view is ReportsFailedView else {
            preconditionFailure("no case for \(type(of: view))")
        }
        return .failed
    }

    fileprivate static func site(_ view: CheckSiteView) -> Site {
        guard let url = URL(string: view.url) else {
            preconditionFailure("no address in \(view.url)")
        }
        return Site(name: named(view.name), url: url)
    }
}

private extension CheckShown.Car {
    init(view: CheckedCarView) {
        name = view.name
        shortName = view.shortName
        headline = CheckShown.headline(view.headline)
        alarm = view.alarm
        fix = view.fix.map { CheckShown.named($0) }
        differingVins = view.differingVins.map { CheckShown.DifferingVins(typed: $0.typed, fromCar: $0.fromCar, canFix: $0.canFix) }
        canKeepVin = view.canKeepVin
        vinSays = view.vinSays.map(CheckShown.VinSays.init(view:))
        carSays = view.carSays.map(CheckShown.CarSays.init(view:))
        reports = view.reports.map { CheckShown.Reports(cars: $0.cars, answer: CheckShown.answer($0)) }
        asksReason = view.asksReason
        sites = view.sites.map(CheckShown.site)
    }
}

private extension CheckShown.Distance {
    init(view: DistanceView) {
        distance = Int(view.distance)
        symbol = view.symbol
    }
}

private extension CheckShown.VinSays {
    init(view: VinSaysView) {
        vin = view.vin
        decoded = view.decoded.map { CheckShown.Decoded(build: CarBuild(view: $0.build), trim: $0.trim, warnings: $0.warnings) }
        lookupTrouble = view.lookupTrouble.map { CheckShown.named($0) }
        canLookUpAgain = view.canLookUpAgain
    }
}

private extension CheckShown.CodeRepair {
    init(view: CodeRepairView) {
        self.init(causes: view.causes, fix: view.fix, costLow: Int(view.costLow), costHigh: Int(view.costHigh))
    }
}

private extension CheckShown.CarSays {
    init(view: CarSaysView) {
        codes = view.codes.map { codes in
            codes.map { CheckShown.FoundCode(code: $0.code, pending: $0.pending, meaning: CheckShown.meaning($0.meaning), repair: $0.repair.map(CheckShown.CodeRepair.init(view:))) }
        }
        storedNotRead = view.storedNotRead
        bmwNotRead = view.bmwNotRead
        selfChecks = view.selfChecks.map { CheckShown.SelfChecks(unfinished: Int($0.unfinished), supported: Int($0.supported)) }
        sinceClear = view.sinceClear.map(CheckShown.sinceClear)
        mileage = CheckShown.mileage(view.mileage)
        vinNote = view.vinNote.map { CheckShown.named($0) }
    }
}
