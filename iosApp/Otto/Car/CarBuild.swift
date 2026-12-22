import OttoShared

struct CarBuild {
    let plant: String?
    let engine: AboutCar.Engine?
    let engineKind: String?
    let horsepower: Int?
    let drive: String?
    let cab: String?
    let gearbox: String?
    let speeds: Int?
}

struct BuildOffer {
    let car: String?
    let plant: String?
    let horsepower: Int?
}

extension CarBuild {
    init(view: BuildView) {
        plant = view.plant
        engine = view.engine.map(AboutCar.engine)
        engineKind = view.engineKind
        horsepower = view.horsepower?.intValue
        drive = view.drive
        cab = view.cab
        gearbox = view.gearbox
        speeds = view.speeds?.intValue
    }
}

extension BuildOffer {
    init(view: BuildOfferView) {
        car = view.car
        plant = view.plant
        horsepower = view.horsepower?.intValue
    }
}
