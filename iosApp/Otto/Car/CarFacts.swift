struct CarFacts {
    struct Monitors {
        let ready: Int
        let total: Int
    }

    struct Odometer {
        let reading: Int
        let unit: String
        let estimated: Bool
    }

    let health: GarageShown.Health
    let codes: Int?
    let monitors: Monitors?
    let odometer: Odometer?
}

extension CarFacts {
    init(car: GarageShown.Car) {
        let scan = car.lastScan
        health = car.health
        codes = scan?.codesCount
        monitors = scan?.monitors.map { Monitors(ready: $0.complete, total: $0.supported) }
        odometer = scan == nil ? nil : car.about.odometer.map { Odometer(reading: $0.distance, unit: $0.symbol, estimated: $0.source == .estimated) }
    }
}
