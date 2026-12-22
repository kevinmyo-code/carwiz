enum AppScreen {
    case home
    case garage
    case car(String)
    indirect case maintenance(String, MaintenancePage, back: AppScreen)
    indirect case liveData(back: AppScreen)
    case codes(String)
    indirect case shareScan(String, back: AppScreen)
    indirect case shareHistory(String, back: AppScreen)
    indirect case giveCar(String, back: AppScreen)
    indirect case driveHistory(String, back: AppScreen)
    case healthHistory(String)
    case repairGuides(String)
    indirect case repairGuide(car: String, guide: String, back: AppScreen)
    case check(String, Check)
    indirect case editDetails(String, back: AppScreen)
    indirect case addCar(back: AppScreen)
    case adapter
    case settings
    case memory
    case notices
    case pastCalls
    case transcript(String)

    enum Check {
        case recalls
        case ownTests
        case leaks
        case leakPlaces(fluid: String)
        case troubleCode(String)
    }
}

extension AppScreen {
    var back: AppScreen? {
        switch self {
        case .home:
            return nil
        case .garage, .car, .adapter, .settings:
            return .home
        case let .maintenance(id, page, back):
            return page.back.map { .maintenance(id, $0, back: back) } ?? back
        case let .liveData(back), let .shareScan(_, back), let .shareHistory(_, back), let .giveCar(_, back), let .driveHistory(_, back), let .addCar(back), let .editDetails(_, back), let .repairGuide(_, _, back):
            return back
        case let .codes(id), let .healthHistory(id), let .repairGuides(id):
            return .car(id)
        case let .check(id, check):
            return check.back.map { AppScreen.check(id, $0) } ?? AppScreen.car(id)
        case .memory, .notices, .pastCalls:
            return .settings
        case .transcript:
            return .pastCalls
        }
    }

    var key: [String] {
        switch self {
        case .home: ["home"]
        case .garage: ["garage"]
        case let .car(id): ["car", id]
        case let .maintenance(id, page, _): [page.key, id]
        case .liveData: ["live data"]
        case let .codes(id): ["codes", id]
        case let .shareScan(id, _): ["share scan", id]
        case let .shareHistory(id, _): ["share history", id]
        case let .giveCar(id, _): ["give car", id]
        case let .driveHistory(id, _): ["drive history", id]
        case let .healthHistory(id): ["health history", id]
        case let .repairGuides(id): ["repair guides", id]
        case let .repairGuide(id, guide, _): ["repair guide", id, guide]
        case let .check(id, check): check.key + [id]
        case let .editDetails(id, _): ["edit details", id]
        case .addCar: ["add car"]
        case .adapter: ["adapter"]
        case .settings: ["settings"]
        case .memory: ["memory"]
        case .notices: ["notices"]
        case .pastCalls: ["past calls"]
        case let .transcript(id): ["transcript", id]
        }
    }

    func leadsBack(to next: AppScreen) -> Bool {
        var step = back
        while let screen = step {
            if screen.key == next.key {
                return true
            }
            step = screen.back
        }
        return false
    }
}

private extension AppScreen.Check {
    var back: AppScreen.Check? {
        switch self {
        case .recalls, .ownTests, .leaks, .troubleCode: nil
        case .leakPlaces: .leaks
        }
    }

    var key: [String] {
        switch self {
        case .recalls: ["recalls"]
        case .ownTests: ["own tests"]
        case .leaks: ["leaks"]
        case let .leakPlaces(fluid): ["leak places", fluid]
        case let .troubleCode(code): ["trouble code", code]
        }
    }
}

private extension MaintenancePage {
    var back: MaintenancePage? {
        switch self {
        case .maintenance: nil
        case .logbook, .intervals: .maintenance
        case .entry: .logbook
        }
    }

    var key: String {
        switch self {
        case .maintenance: "maintenance"
        case .logbook: "logbook"
        case .entry: "logbook entry"
        case .intervals: "intervals"
        }
    }
}
