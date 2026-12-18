struct HomeFacts {
    struct Monitors {
        let ready: Int
        let total: Int
    }

    struct Odometer {
        let reading: Int
        let unit: String
    }

    struct TopCode {
        let code: String
        let meaning: String
    }

    let health: GarageShown.Health
    let codes: Int?
    let monitors: Monitors?
    let odometer: Odometer?
    let topCode: TopCode?
}

extension HomeFacts {
    init(car: GarageShown.Car) {
        let scan = car.lastScan
        health = car.health
        codes = scan?.codesCount
        monitors = scan?.monitors.map { Monitors(ready: $0.complete, total: $0.supported) }
        odometer = scan == nil ? nil : car.about.odometer.map { Odometer(reading: $0.distance, unit: $0.symbol) }
        topCode = car.codes?.rows.first.map { TopCode(code: $0.code, meaning: $0.meaning ?? CodesWords.unknownMeaning) }
    }
}
