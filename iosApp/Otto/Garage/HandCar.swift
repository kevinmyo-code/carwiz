import OttoShared

struct HandCar {
    var name = ""
    var vin = ""
    var make = ""
    var model = ""
    var year = ""
    var engine = ""
    var fuel: String?
    var odometer = ""
}

extension HandCar {
    init(details: CarDetailsFields) {
        self.init(make: details.make, model: details.model, year: details.year, engine: details.engine, fuel: details.fuel, odometer: details.odometer)
    }

    var details: CarDetailsFields {
        CarDetailsFields(make: make, model: model, year: year, engine: engine, fuel: fuel, odometer: odometer)
    }
}
