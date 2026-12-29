import Foundation
import OttoShared

struct GarageShown {
    struct Car: Identifiable {
        let id: String
        let name: String
        let vin: String?
        var vinFromCar = true
        let selected: Bool
        let health: Health
        let missing: [String]
        let about: AboutCar
        let codes: CarCodes?
        let lastScan: LastScan?
        var healthHistory: HealthHistoryShown? = nil
        let maintenance: Maintenance
        let guides: [RepairGuide]
        let take: OttosTake
        var repairAsk: RepairAsk? = nil
        var build: CarBuild? = nil
        var buildOffer: BuildOffer? = nil
        var options: [SheetOption] = []
        var photo: CarPhoto?
        let source: GarageCarView?

        var vinChangeable: Bool {
            vin == nil || !vinFromCar
        }
    }

    enum Health {
        case notScanned
        case clear(scanned: Date)
        case noMonitors(scanned: Date)
        case stillChecking(scanned: Date, ready: Int, supported: Int)
        case incomplete(scanned: Date)
        case trouble(scanned: Date, engineLight: Bool, codes: Int)
    }

    enum Home {
        case own(Car)
        case another
        case none
    }

    enum LinkStage {
        case connecting
        case connected
        case waiting
        case paused
        case asleep
        case lost(problem: String)
    }

    struct Link {
        let stage: LinkStage
        let adapter: String

        var active: Bool {
            switch stage {
            case .connecting, .connected, .waiting, .paused:
                return true
            case .asleep, .lost:
                return false
            }
        }

        var connecting: Bool {
            switch stage {
            case .connecting, .waiting:
                return true
            case .connected, .paused, .asleep, .lost:
                return false
            }
        }
    }

    enum Lamp: String {
        case noAdapter = "NoAdapter"
        case waiting = "Waiting"
        case connected = "Connected"
        case stopped = "Stopped"
    }

    struct Adapter: Identifiable {
        let id: String
        let name: String?
        let source: FoundAdapterView?
    }

    enum Scan {
        case idle
        case searching([Adapter])
        case seen([Adapter])
        case reading(adapter: String)
        case failed(problem: String)
    }

    struct CouldBe: Identifiable {
        let id: String
        let name: String
        let mistyped: Bool
        var main = false
        let source: CouldBeCarView?
    }

    struct NewCar {
        var visit = 0
        let vin: String?
        var readAs: String? = nil
        var clashesWith: String? = nil
        var addIsMain = false
        var mayBeSaved = false
        let couldBe: [CouldBe]
    }

    enum Problem {
        case unreadable
        case vinNotRead(car: String, saved: String)
        case detailsNotRead(car: String, saved: String)
    }

    struct OtherCar {
        let id: String
        let name: String
    }

    struct Hot {
        let car: String
        let coolant: String
    }

    let loaded: Bool
    let cars: [Car]
    let home: Home
    let link: Link?
    let lamp: Lamp
    let heldKey: String?
    let scan: Scan
    let foundCar: String?
    let newCar: NewCar?
    let problems: [Problem]
    let notesNotCleared: Int64?
    var notSaved: Int64? = nil
    var hot: Hot? = nil
    var otherCar: OtherCar? = nil

    static let loading = GarageShown(loaded: false, cars: [], home: .none, link: nil, lamp: .noAdapter, heldKey: nil, scan: .idle, foundCar: nil, newCar: nil, problems: [], notesNotCleared: nil)

    var held: Bool {
        heldKey != nil
    }

    func car(_ id: String) -> Car? {
        cars.first { $0.id == id }
    }
}

extension GarageShown {
    init(page: GaragePageView, photo: (GarageCarView) -> CarPhoto?) {
        loaded = true
        cars = page.cars.map { GarageShown.car($0, photo: photo) }
        home = GarageShown.home(page.home, photo: photo)
        link = page.link.map(GarageShown.link)
        lamp = GarageShown.lamp(page.lamp)
        heldKey = page.heldKey
        scan = GarageShown.scan(page.scan)
        foundCar = page.foundCar
        newCar = page.newCar.map { offer in
            NewCar(
                visit: Int(offer.visit),
                vin: offer.vin,
                readAs: offer.readAs,
                clashesWith: offer.clashesWith,
                addIsMain: offer.addIsMain,
                mayBeSaved: offer.mayBeSaved,
                couldBe: offer.couldBe.map { CouldBe(id: $0.key, name: $0.name, mistyped: $0.mistyped, main: $0.main, source: $0) }
            )
        }
        problems = page.problems.map(GarageShown.problem)
        notesNotCleared = page.notesNotCleared?.int64Value
        notSaved = page.notSaved?.int64Value
        hot = page.hot.map { Hot(car: $0.carKey, coolant: $0.coolant) }
        otherCar = page.otherCar.map { OtherCar(id: $0.carKey, name: $0.name) }
    }

    private static func car(_ car: GarageCarView, photo: (GarageCarView) -> CarPhoto?) -> Car {
        Car(id: car.key, name: car.name, vin: car.vin, vinFromCar: car.vinFromCar, selected: car.selected, health: health(car.health), missing: car.missing, about: AboutCar(view: car.about), codes: car.codes.map(CarCodes.init(view:)), lastScan: car.lastScan.map(LastScan.init(view:)), healthHistory: car.timeline.map(HealthHistoryShown.init(view:)), maintenance: Maintenance(view: car.maintenance), guides: car.guides.map(RepairGuide.init(view:)), take: OttosTake(view: car.take), repairAsk: car.repairTap.map(RepairAsk.init(view:)), build: car.build.map(CarBuild.init(view:)), buildOffer: car.buildOffer.map(BuildOffer.init(view:)), options: car.factoryOptions.map(SheetOption.init(view:)), photo: photo(car), source: car)
    }

    private static func home(_ home: HomeCarView, photo: (GarageCarView) -> CarPhoto?) -> Home {
        if let own = home as? HomeOwnCarView {
            return .own(car(own.car, photo: photo))
        }
        return home is HomeAnotherCarView ? .another : .none
    }

    private static func health(_ health: HealthView) -> Health {
        if let clear = health as? HealthClearView {
            return .clear(scanned: Date(timeIntervalSince1970: clear.scannedSeconds))
        }
        if let none = health as? HealthNoMonitorsView {
            return .noMonitors(scanned: Date(timeIntervalSince1970: none.scannedSeconds))
        }
        if let checking = health as? HealthStillCheckingView {
            return .stillChecking(scanned: Date(timeIntervalSince1970: checking.scannedSeconds), ready: Int(checking.ready), supported: Int(checking.supported))
        }
        if let incomplete = health as? HealthIncompleteView {
            return .incomplete(scanned: Date(timeIntervalSince1970: incomplete.scannedSeconds))
        }
        if let trouble = health as? HealthTroubleView {
            return .trouble(scanned: Date(timeIntervalSince1970: trouble.scannedSeconds), engineLight: trouble.engineLight, codes: Int(trouble.codes))
        }
        return .notScanned
    }

    private static func lamp(_ key: String) -> Lamp {
        guard let lamp = Lamp(rawValue: key) else {
            preconditionFailure("no adapter lamp for \(key)")
        }
        return lamp
    }

    private static func link(_ link: LinkView) -> Link {
        Link(stage: stage(link), adapter: link.adapter)
    }

    private static func stage(_ link: LinkView) -> LinkStage {
        if let lost = link as? LinkLostView {
            return .lost(problem: lost.problem)
        }
        if link is LinkConnectedView {
            return .connected
        }
        if link is LinkWaitingView {
            return .waiting
        }
        if link is LinkPausedView {
            return .paused
        }
        if link is LinkAsleepView {
            return .asleep
        }
        return .connecting
    }

    private static func scan(_ scan: ScanView) -> Scan {
        if let searching = scan as? ScanSearchingView {
            return .searching(searching.adapters.map { Adapter(id: $0.key, name: $0.name, source: $0) })
        }
        if let seen = scan as? ScanSeenView {
            return .seen(seen.adapters.map { Adapter(id: $0.key, name: $0.name, source: $0) })
        }
        if let reading = scan as? ScanReadingView {
            return .reading(adapter: reading.adapter)
        }
        if let failed = scan as? ScanFailedView {
            return .failed(problem: failed.problem)
        }
        return .idle
    }

    private static func problem(_ problem: GarageProblemView) -> Problem {
        if let vin = problem as? VinNotReadView {
            return .vinNotRead(car: vin.carName, saved: vin.savedText)
        }
        if let details = problem as? DetailsNotReadView {
            return .detailsNotRead(car: details.carName, saved: details.savedText)
        }
        return .unreadable
    }
}
