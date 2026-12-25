import Foundation
import OttoShared

enum GarageShot {
    case home(GarageShown, rateAsk: PastCallsShown.RateAsk? = nil, down: CGFloat = 0, sheet: CarSheet? = nil)
    case aboutCar(GarageShown.Car)
    case codes(GarageShown.Car, CodesStep)
    case maintenance(GarageShown.Car)
    case intervals(GarageShown.Car)
    case guides(GarageShown.Car)
    case guide(GarageShown.Car, RepairGuide)
    case logbook(GarageShown.Car, adding: Bool)
    case logbookEntry(GarageShown.Car, LogbookEntryScreen.Asking)
    case adapter(GarageShown, notificationsOff: Bool = false)
    case addCar(GarageShown.Scan)
    case firstRun

    static let all: [String: GarageShot] = [
        "notificationsoff": .adapter(connected, notificationsOff: true),
        "pick": .addCar(.searching(adapters)),
        "reading": .addCar(.reading(adapter: "OBDLink CX")),
        "bluetoothoff": .addCar(.failed(problem: "BluetoothOff")),
        "notallowed": .addCar(.failed(problem: "NotAllowed")),
        "noadapter": .addCar(.failed(problem: "NoAdapterFound")),
        "newcar": .home(with(scan: .idle, newCar: GarageShown.NewCar(vin: "1HGCM82633A004352", addIsMain: true, couldBe: []))),
        "newcar-clash": .home(with(scan: .idle, newCar: otherTruck)),
        "homeswitch": .home(adapterInTheTruck),
        "addcar": .addCar(.idle),
        "firstrun": .firstRun,
        "homecar": .home(connected),
        "homeclear": .home(only(clearCar)),
        "homechecking": .home(only(checkingCar)),
        "homenone": .home(GarageShown(loaded: true, cars: [], home: .none, link: nil, lamp: .noAdapter, heldKey: nil, scan: .idle, foundCar: nil, newCar: nil, problems: [], notesNotCleared: nil)),
        "homerate": .home(connected, rateAsk: PastCallsShown.RateAsk(question: .howItWent, source: nil)),
        "homeratewhy": .home(connected, rateAsk: PastCallsShown.RateAsk(question: .whatWentWrong, source: nil)),
        "homebuild": .home(only(builtTruck)),
        "homeone": .home(only(cars[0])),
        "homemany": .home(with(scan: .idle, cars: cars + [builtTruck])),
        "homephoto": .home(only(photographed)),
        "homenopicture": .home(only(clearCar)),
        "homewaiting": .home(with(scan: .idle, link: GarageShown.Link(stage: .waiting, adapter: "OBDLink CX"), lamp: .waiting)),
        "adapter": .adapter(with(scan: .searching(adapters), link: GarageShown.Link(stage: .connected, adapter: "OBDLink CX"))),
        "adapternone": .adapter(with(scan: .idle)),
        "adapterlost": .adapter(with(scan: .failed(problem: "BluetoothOff"), link: GarageShown.Link(stage: .lost(problem: "NotAllowed"), adapter: "OBDLink CX"), lamp: .stopped)),
        "car": .home(only(cars[0]), down: 620),
        "codes": .codes(cars[0], .idle),
        "codes-scanning": .codes(cars[0], .scanning),
        "carnew": .home(only(cars[1])),
        "carclear": .home(only(clearCar), down: 620),
        "carchecking": .home(only(checkingCar), down: 620),
        "carbmw": .home(only(bmwCar), down: 620),
        "carfixed": .home(only(fixedCar), down: 500),
        "carbuild": .aboutCar(builtTruck),
        "vin-none": .aboutCar(cars[1]),
        "vin-typed": .aboutCar(typedTruck),
        "vin-sheet": .home(only(cars[1]), sheet: .vin),
        "maintenance": .maintenance(cars[0]),
        "maintenancenone": .maintenance(cars[1]),
        "service-intervals": .intervals(cars[0]),
        "repair-guides": .guides(cars[0]),
        "repair-guide": .guide(cars[0], beltGuide),
        "logbook": .logbook(cars[0], adding: false),
        "logbooknone": .logbook(cars[1], adding: false),
        "logbook-add": .logbook(cars[0], adding: true),
        "logbook-entry": .logbookEntry(cars[0], .nothing),
        "edit-entry": .logbookEntry(cars[0], .edit),
        "delete-entry": .logbookEntry(cars[0], .delete),
    ]

    static let scanned = Date(timeIntervalSince1970: 1_796_893_200)

    private static let accord = AboutCar(
        lookup: .decoded(warnings: []),
        details: AboutCar.Details(make: "Honda", model: "Accord", year: 2003, engine: .combustion(liters: 3.0, cylinders: 6), fuel: "Gasoline", fromUser: ["Fuel"]),
        odometer: AboutCar.Odometer(distance: 148_210, symbol: "mi", read: scanned, source: .car, old: false),
        lastRead: nil,
        reportsNoOdometer: false
    )

    private static let oilDue = DueService(item: "OilChange", state: .dueSoon, distance: 400, symbol: "mi", days: 23, months: nil)

    private static let belt = LoggedService(
        id: 0,
        work: .described("Replaced the serpentine belt"),
        done: .on(DateComponents(year: 2026, month: 11, day: 9)),
        distance: 92_870,
        symbol: "mi",
        stored: LoggedService.Stored(name: "belt", addedOnCall: false, source: nil),
        details: LoggedService.Details(costCents: 14_800, doneBy: "Midas on Main St", note: "Gates belt. The old one was cracked.")
    )

    private static let tires = LoggedService(id: 1, work: .listed("TireRotation"), done: .on(DateComponents(year: 2026, month: 7, day: 6)), distance: 89_400, symbol: "mi", stored: LoggedService.Stored(name: "tires", addedOnCall: false, source: nil), details: LoggedService.Details(costCents: 4_000))

    private static let oil = LoggedService(id: 2, work: .listed("OilChange"), done: .on(DateComponents(year: 2026, month: 5, day: 20)), distance: 88_120, symbol: "mi", stored: LoggedService.Stored(name: "oil", addedOnCall: true, source: nil), details: LoggedService.Details(costCents: 6_200))

    private static func day(_ month: Int, _ day: Int) -> Date {
        Calendar.gregorian.date(from: DateComponents(year: 2026, month: month, day: day, hour: 12)) ?? scanned
    }

    private static let catalyst = Logbook.Line.codes(Logbook.CodeRow(at: day(12, 14), codes: ["P0420", "P0171"], distance: 93_010))
    private static let misfireCleared = Logbook.Line.clear(Logbook.CodeRow(at: day(10, 2), codes: ["P0300"], distance: 92_150), end: .cleared)
    private static let misfire = Logbook.Line.codes(Logbook.CodeRow(at: day(9, 28), codes: ["P0300"], distance: 92_140))

    private static let dailyMaintenance = Maintenance(
        log: [belt, tires, oil],
        logbook: Logbook(
            all: Logbook.Table(lines: [catalyst, .service(belt), misfireCleared, misfire, .service(tires), .service(oil)], showsCost: true),
            service: Logbook.Table(lines: [.service(belt), .service(tires), .service(oil)], showsCost: true),
            codes: Logbook.Table(lines: [catalyst, misfireCleared, misfire], showsCost: false)
        ),
        due: [oilDue, DueService(item: "TireRotation", state: .notDue, distance: 2_100, symbol: "mi", days: nil, months: 3)],
        noRecord: ["BrakePads"],
        summary: .logged(overdue: 0, dueSoon: 1, next: oilDue),
        intervals: [
            IntervalEntry(item: "OilChange", every: "5000", orEvery: "6"),
            IntervalEntry(item: "TireRotation", every: "6000", orEvery: "6"),
            IntervalEntry(item: "BrakePads", every: "12000", orEvery: "12"),
        ],
        mileageNow: "93342"
    )

    private static let troubleCodes = CarCodes(
        rows: [
            CarCodes.Row(code: "P0301", kinds: [.stored, .permanent], meaning: "Cylinder 1 Misfire Detected", frame: .saved(misfireFrame)),
            CarCodes.Row(code: "P1456", kinds: [.pending], meaning: CodesWords.makerSpecificMeaning, frame: .noneForCode),
        ],
        noCodes: false,
        failures: [],
        bmw: nil
    )

    private static let misfireFrame = CodeFrame.Sheet(
        read: scanned,
        condition: .idle,
        rows: [
            CodeFrame.Row(name: "Long term fuel trim bank 1", figure: "+14.1", unit: "%", bar: CodeFrame.Bar(dot: 0.78, normal: CodeFrame.Normal(from: 0.3, to: 0.7, verdict: .high))),
            CodeFrame.Row(name: "Coolant temperature", figure: "190", unit: "°F", bar: CodeFrame.Bar(dot: 0.68, normal: CodeFrame.Normal(from: 0.62, to: 0.81, verdict: .inRange))),
            CodeFrame.Row(name: "Engine speed", figure: "780", unit: "rpm", bar: CodeFrame.Bar(dot: 0.11, normal: CodeFrame.Normal(from: 0.09, to: 0.14, verdict: .inRange))),
            CodeFrame.Row(name: "Mass air flow", figure: "1.6", unit: "g/s", bar: CodeFrame.Bar(dot: 0.03, normal: CodeFrame.Normal(from: 0.04, to: 0.14, verdict: .low))),
            CodeFrame.Row(name: "Vehicle speed", figure: "0", unit: "mph", bar: CodeFrame.Bar(dot: 0, normal: nil)),
            CodeFrame.Row(name: "Throttle position", figure: nil, unit: "%", bar: nil),
        ]
    )

    private static let troubleScan = LastScan(
        scanned: scanned,
        activeCodes: 2,
        codesRead: true,
        monitors: LastScan.Monitors(
            complete: 4,
            supported: 5,
            rows: [
                LastScan.MonitorRow(monitor: "Misfire", ready: true),
                LastScan.MonitorRow(monitor: "FuelSystem", ready: true),
                LastScan.MonitorRow(monitor: "Components", ready: true),
                LastScan.MonitorRow(monitor: "Catalyst", ready: false),
                LastScan.MonitorRow(monitor: "OxygenSensor", ready: true),
            ]
        )
    )

    private static let beltGuide = RepairGuide(
        id: "n52-drive-belt",
        title: "Drive belt, tensioner, and idler pulley",
        signs: "The belt squeals or chirps, looks cracked, or a pulley feels rough when you spin it.",
        difficulty: .easy,
        time: "1 to 2 hours",
        tools: ["T60 Torx bit and a breaker bar", "Torque wrench"],
        parts: ["Drive belt", "Belt tensioner and a new bolt", "Idler pulley"],
        steps: ["With the engine off and cool, take a photo of how the belt runs.", "Turn the tensioner to take the tension off, and slip the belt off.", "Fit the new tensioner and idler pulley, then route the new belt to match your photo."],
        cautions: ["The tensioner bolt is single use. Fit a new one and torque it to the factory value."],
        source: URL(string: "https://www.e90post.com/forums/showthread.php?p=11091236")!
    )

    private static let asks = CallAsk.Companion.shared

    private static let dailyTake = OttosTake.steps([
        OttosTake.Row(step: .fixFirst(codes: "P0301", first: "spark plugs", then: "ignition coil"), ask: asks.checkFirst(codes: ["P0301"], first: RepairKind.sparkplugs)),
        OttosTake.Row(step: .unexplained(codes: "P1456", count: 1), ask: asks.findCause(codes: ["P1456"])),
        OttosTake.Row(step: .service(oilDue), ask: asks.service(item: ServiceItem.oilchange)),
    ])

    static let cars = [
        GarageShown.Car(id: "c1", name: "Daily driver", vin: "1HGCM82633A004352", selected: true, health: .trouble(scanned: scanned, engineLight: true, codes: 2), missing: [], about: accord, codes: troubleCodes, lastScan: troubleScan, healthHistory: .troubled, maintenance: dailyMaintenance, guides: [beltGuide], take: dailyTake, photo: nil, source: nil),
        GarageShown.Car(id: "c2", name: "Weekend car", vin: nil, selected: false, health: .notScanned, missing: ["make", "model", "year"], about: AboutCar(lookup: .needsVin, details: .none, odometer: nil, lastRead: nil, reportsNoOdometer: false), codes: nil, lastScan: nil, maintenance: .empty, guides: [], take: .needsScan, photo: nil, source: nil),
    ]

    private static let clearScan = LastScan(
        scanned: scanned,
        activeCodes: 0,
        codesRead: true,
        monitors: LastScan.Monitors(complete: 5, supported: 5, rows: [])
    )

    private static let otherTruck = GarageShown.NewCar(
        vin: "1FTEW1EG0GFA00001",
        readAs: "2016 Ford F-150",
        clashesWith: "Daily driver",
        mayBeSaved: true,
        couldBe: [
            GarageShown.CouldBe(id: "c2", name: "Weekend car", mistyped: false, main: true, source: nil),
            GarageShown.CouldBe(id: "c1", name: "Daily driver", mistyped: false, source: nil),
        ]
    )

    private static let adapterInTheTruck: GarageShown = {
        var shown = connected
        shown.otherCar = GarageShown.OtherCar(id: "c2", name: "Weekend car")
        return shown
    }()

    private static let photographed: GarageShown.Car = {
        var car = cars[0]
        car.photo = SamplePhoto.car
        return car
    }()

    private static let clearCar = GarageShown.Car(
        id: "c3",
        name: "Weekend car",
        vin: "JTDKB20U093498211",
        selected: true,
        health: .clear(scanned: scanned),
        missing: ["odometer"],
        about: AboutCar(lookup: .needsVin, details: .none, odometer: nil, lastRead: nil, reportsNoOdometer: false),
        codes: CarCodes(rows: [], noCodes: true, failures: [], bmw: nil),
        lastScan: clearScan,
        maintenance: .empty,
        guides: [],
        take: .allClear,
        photo: nil,
        source: nil
    )

    private static let fixedCar = GarageShown.Car(
        id: "c6",
        name: "Daily driver",
        vin: "1HGCM82633A004352",
        selected: true,
        health: .clear(scanned: scanned),
        missing: [],
        about: accord,
        codes: CarCodes(rows: [], noCodes: true, failures: [], bmw: nil),
        lastScan: clearScan,
        maintenance: dailyMaintenance,
        guides: [],
        take: .steps([OttosTake.Row(step: .service(oilDue), ask: asks.service(item: ServiceItem.oilchange))]),
        repairAsk: RepairAsk(question: .part("ignition coil"), about: "P0301", hasCodes: true, source: nil),
        photo: nil,
        source: nil
    )

    private static let typedTruck: GarageShown.Car = {
        var truck = builtTruck
        truck.vinFromCar = false
        return truck
    }()

    static let builtTruck = GarageShown.Car(
        id: "c7",
        name: "Weekend truck",
        vin: "1FTEW1EG0GZ000000",
        selected: true,
        health: .clear(scanned: scanned),
        missing: [],
        about: AboutCar(
            lookup: .decoded(warnings: []),
            details: AboutCar.Details(make: "Ford", model: "F-150", year: 2016, engine: .combustion(liters: 3.5, cylinders: 6), fuel: "Gasoline", fromUser: []),
            odometer: nil,
            lastRead: nil,
            reportsNoOdometer: false
        ),
        codes: CarCodes(rows: [], noCodes: true, failures: [], bmw: nil),
        lastScan: clearScan,
        maintenance: .empty,
        guides: [],
        take: .allClear,
        build: CarBuild(plant: "Dearborn, Michigan", engine: .combustion(liters: 3.5, cylinders: 6), engineKind: "turbo V6", horsepower: 365, drive: "FourWheel", cab: "Crew", gearbox: nil, speeds: nil),
        buildOffer: BuildOffer(car: "F-150", plant: "Dearborn, Michigan", horsepower: 365),
        photo: nil,
        source: nil
    )

    private static let checkingCar = GarageShown.Car(
        id: "c5",
        name: "Weekend car",
        vin: nil,
        selected: true,
        health: .stillChecking(scanned: scanned, ready: 3, supported: 7),
        missing: [],
        about: accord,
        codes: CarCodes(rows: [], noCodes: true, failures: [], bmw: nil),
        lastScan: LastScan(
            scanned: scanned,
            activeCodes: 0,
            codesRead: true,
            monitors: LastScan.Monitors(complete: 3, supported: 7, rows: [])
        ),
        maintenance: .empty,
        guides: [],
        take: .stillChecking,
        photo: nil,
        source: nil
    )

    private static let bmwCar = GarageShown.Car(
        id: "c4",
        name: "F30",
        vin: "WBA8E9G50GNT00001",
        selected: true,
        health: .trouble(scanned: scanned, engineLight: true, codes: 1),
        missing: [],
        about: AboutCar(lookup: .needsVin, details: .none, odometer: nil, lastRead: nil, reportsNoOdometer: false),
        codes: CarCodes(
            rows: [CarCodes.Row(code: "P0011", kinds: [.stored], meaning: "\"A\" Camshaft Position - Timing Over-Advanced or System Performance (Bank 1)", frame: .noneForCode)],
            noCodes: false,
            failures: [],
            bmw: .read([
                BmwCodes.Row(code: "130108", failingNow: true, meaning: .listed(text: "intake VANOS did not reach the cam position the engine computer asked for", bulletin: "SI B12 14 12")),
                BmwCodes.Row(code: "134E08", failingNow: false, meaning: .listed(text: "Valvetronic eccentric shaft position does not make sense", bulletin: "SI B11 06 16")),
                BmwCodes.Row(code: "480A12", failingNow: false, meaning: .unlisted),
            ])
        ),
        lastScan: LastScan(scanned: scanned, activeCodes: 4, codesRead: true, monitors: nil),
        maintenance: .empty,
        guides: [],
        take: .steps([OttosTake.Row(step: .unexplained(codes: "P0011", count: 1), ask: asks.findCause(codes: ["P0011"]))]),
        photo: nil,
        source: nil
    )

    private static let adapters = [
        GarageShown.Adapter(id: "6F1B2C3D-0000-4E5F-8A9B-0C1D2E3F4A5B", name: "OBDLink CX", source: nil),
        GarageShown.Adapter(id: "9A8B7C6D-1111-4E5F-8A9B-0C1D2E3F4A5B", name: "VEEPEAK", source: nil),
        GarageShown.Adapter(id: "1C2D3E4F-2222-4E5F-8A9B-0C1D2E3F4A5B", name: nil, source: nil),
    ]

    private static let connected = with(scan: .idle, link: GarageShown.Link(stage: .connected, adapter: "OBDLink CX"))

    private static func only(_ car: GarageShown.Car) -> GarageShown {
        with(scan: .idle, cars: [car])
    }

    private static func with(scan: GarageShown.Scan, link: GarageShown.Link? = nil, lamp: GarageShown.Lamp = .connected, newCar: GarageShown.NewCar? = nil, cars: [GarageShown.Car] = GarageShot.cars) -> GarageShown {
        GarageShown(loaded: true, cars: cars, home: .own(cars[0]), link: link, lamp: link == nil ? .noAdapter : lamp, heldKey: link == nil ? nil : adapters[0].id, scan: scan, foundCar: nil, newCar: newCar, problems: [], notesNotCleared: nil)
    }
}
