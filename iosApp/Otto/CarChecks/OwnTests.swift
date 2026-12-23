import OttoShared

enum OwnTests {
    case reading
    case tooOld
    case noneShared
    case unavailable(why: String)
    case reported(Report)

    struct Report {
        let cylinders: [Cylinder]
        let allCylinders: Misfires?
        let tests: [SystemTest]
        let notRead: [String]
    }

    struct Cylinder {
        let number: Int
        let misfires: Misfires
    }

    struct Misfires {
        let thisDrive: Int?
        let lastTen: Int?
    }

    struct SystemTest {
        let name: String
        let monitor: String
        let figure: String
        let lowest: String?
        let highest: String?
        let outcome: Outcome
    }

    enum Outcome: String {
        case notRunYet = "NotRunYet"
        case passedWithNoLimit = "PassedWithNoLimit"
        case passedWithMargin = "PassedWithMargin"
        case passedCloseToLimit = "PassedCloseToLimit"
        case failed = "Failed"
    }
}

extension OwnTests {
    init(view: TestResultsView) {
        if let reported = view as? TestsReportedView {
            self = .reported(Report(view: reported))
        } else if let unavailable = view as? TestsUnavailableView {
            self = .unavailable(why: unavailable.why)
        } else if view is TestsTooOldView {
            self = .tooOld
        } else if view is TestsNoneSharedView {
            self = .noneShared
        } else {
            guard view is TestsReadingView else {
                preconditionFailure("no case for \(view)")
            }
            self = .reading
        }
    }
}

private extension OwnTests.Report {
    init(view: TestsReportedView) {
        self.init(
            cylinders: view.cylinders.map { OwnTests.Cylinder(number: Int($0.cylinder), misfires: OwnTests.Misfires(view: $0.count)) },
            allCylinders: view.allCylinders.map(OwnTests.Misfires.init(view:)),
            tests: view.tests.map(OwnTests.SystemTest.init(view:)),
            notRead: view.notRead
        )
    }
}

private extension OwnTests.Misfires {
    init(view: MisfireCountView) {
        self.init(thisDrive: view.thisDrive?.intValue, lastTen: view.lastTenAverage?.intValue)
    }
}

private extension OwnTests.SystemTest {
    init(view: CarTestView) {
        guard let outcome = OwnTests.Outcome(rawValue: view.outcome) else {
            preconditionFailure("no test outcome named \(view.outcome)")
        }
        self.init(name: view.name, monitor: view.monitor, figure: view.figure, lowest: view.lowest, highest: view.highest, outcome: outcome)
    }
}
