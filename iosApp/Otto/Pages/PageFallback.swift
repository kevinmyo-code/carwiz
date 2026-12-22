extension AppScreen {
    func orFallback(garage: GarageShown, pastCalls: PastCallsShown) -> AppScreen {
        switch self {
        case .home, .garage, .liveData, .addCar, .adapter, .settings, .memory, .notices, .pastCalls:
            return self
        case let .car(id), let .maintenance(id, _, _), let .codes(id), let .shareScan(id, _), let .shareHistory(id, _), let .giveCar(id, _), let .driveHistory(id, _), let .repairGuides(id):
            return garage.car(id) == nil ? .garage : self
        case let .healthHistory(id):
            return garage.car(id)?.healthHistory == nil ? .garage : self
        case let .repairGuide(id, guide):
            return garage.car(id)?.guides.contains { $0.id == guide } == true ? self : .garage
        case let .freezeFrame(id, code):
            return garage.car(id)?.codes?.rows.contains { $0.code == code } == true ? self : .garage
        case let .transcript(id):
            return pastCalls.found(id) == nil ? .pastCalls : self
        }
    }
}
