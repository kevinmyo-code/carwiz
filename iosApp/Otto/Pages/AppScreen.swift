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
    case repairGuide(car: String, guide: String)
    case freezeFrame(car: String, code: String)
    indirect case addCar(back: AppScreen)
    case adapter
    case settings
    case memory
    case notices
    case pastCalls
    case transcript(String)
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
        case let .liveData(back), let .shareScan(_, back), let .shareHistory(_, back), let .giveCar(_, back), let .driveHistory(_, back), let .addCar(back):
            return back
        case let .codes(id), let .healthHistory(id), let .repairGuides(id), let .freezeFrame(id, _):
            return .car(id)
        case let .repairGuide(id, _):
            return .repairGuides(id)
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
        case let .repairGuide(id, guide): ["repair guide", id, guide]
        case let .freezeFrame(id, code): ["freeze frame", id, code]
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
