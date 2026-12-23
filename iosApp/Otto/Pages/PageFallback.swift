extension AppScreen {
    func orFallback(garage: GarageShown, pastCalls: PastCallsShown) -> AppScreen {
        switch self {
        case .home, .addCar, .adapter, .settings, .memory, .notices, .pastCalls:
            return self
        case let .car(id), let .maintenance(id, _), let .liveData(id), let .codes(id), let .shareScan(id, _), let .shareHistory(id, _), let .giveCar(id, _), let .car3d(id), let .carWalk(id), let .driveHistory(id), let .repairGuides(id), let .editDetails(id, _):
            return garage.car(id) == nil ? .home : self
        case let .healthHistory(id):
            return garage.car(id)?.healthHistory == nil ? .home : self
        case let .repairGuide(id, guide, _):
            return garage.car(id)?.guides.contains { $0.id == guide } == true ? self : .home
        case let .check(id, .troubleCode(code)):
            guard let car = garage.car(id) else { return .home }
            return car.codes?.rows.contains { $0.code == code } == true ? self : .car(id)
        case let .check(id, _):
            return garage.car(id) == nil ? .home : self
        case let .transcript(id):
            return pastCalls.found(id) == nil ? .pastCalls : self
        }
    }
}
