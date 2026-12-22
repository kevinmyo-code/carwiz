import Foundation

enum CheckShots {
    static let all: [String: CheckShown] = [
        "check-start": .start,
        "check-vin": checked(headline: .recalls(6, cars: accords)),
        "check-cleared": checked(headline: .clearedDistance(driven), alarm: true, carSays: carSays(vinNote: .matches)),
        "check-mismatch": checked(
            headline: .vinsDiffer,
            alarm: true,
            differingVins: CheckShown.DifferingVins(typed: adVin, fromCar: dashVin, canFix: true),
            vin: dashVin,
            carSays: carSays(vinNote: .differs)
        ),
    ]

    static let garage = GarageShown(loaded: true, cars: GarageShot.cars, home: .another, callLive: false, link: nil, lamp: .connected, heldKey: nil, scan: .idle, foundCar: nil, newCar: nil, problems: [], notesNotCleared: nil)

    private static let adVin = "1HGCV1F3XJA000417"
    private static let dashVin = "1HGCV1F1XJA009052"
    private static let accords = "2018 Accords"
    private static let driven = CheckShown.Distance(distance: 12, symbol: "mi")

    private static let accord = CheckShown.Decoded(
        build: CarBuild(plant: "Marysville, Ohio", engine: .combustion(liters: 1.5, cylinders: 4), engineKind: "turbo 4-cylinder", horsepower: nil, drive: "FrontWheel", cab: nil, gearbox: "Cvt", speeds: nil),
        trim: "Sport",
        warnings: []
    )

    private static let sites: [CheckShown.Site] = [
        (CheckShown.SiteName.recallsOnThisCar, "https://www.nhtsa.gov/recalls"),
        (CheckShown.SiteName.theftAndSalvage, "https://www.nicb.org/vincheck"),
        (CheckShown.SiteName.titleHistory, "https://www.vinaudit.com/"),
    ].compactMap { name, address in
        URL(string: address).map { CheckShown.Site(name: name, url: $0) }
    }

    private static func carSays(vinNote: CheckShown.VinNote) -> CheckShown.CarSays {
        CheckShown.CarSays(
            codes: [],
            storedNotRead: false,
            bmwNotRead: false,
            selfChecks: CheckShown.SelfChecks(unfinished: 3, supported: 8),
            sinceClear: .driven(driven, atLeast: false),
            mileage: .read(CheckShown.Distance(distance: 84_209, symbol: "mi")),
            vinNote: vinNote
        )
    }

    private static func checked(
        headline: CheckShown.Headline,
        alarm: Bool = false,
        differingVins: CheckShown.DifferingVins? = nil,
        vin: String = adVin,
        carSays: CheckShown.CarSays? = nil
    ) -> CheckShown {
        CheckShown(
            reason: .buying,
            callLive: false,
            entry: nil,
            step: .waiting,
            found: CheckShown.Car(
                name: "2018 Honda Accord",
                shortName: "2018 Accord",
                headline: headline,
                alarm: alarm,
                fix: nil,
                differingVins: differingVins,
                canKeepVin: true,
                vinSays: CheckShown.VinSays(vin: vin, decoded: accord),
                carSays: carSays,
                reports: CheckShown.Reports(cars: accords, answer: .found(recalls: 6, complaints: [CheckShown.Complaints(part: "Engine", count: 569), CheckShown.Complaints(part: "Forward collision avoidance", count: 1346)])),
                asksReason: false,
                sites: sites
            )
        )
    }
}
