import Combine
import OttoShared

final class OwnCarChecksModel: ObservableObject {
    @Published private(set) var codeFacts = CodeFacts.loading
    @Published private(set) var ownTests = OwnTests.reading
    @Published private(set) var canReadTestsAgain = false
    @Published private(set) var recalls = CarRecalls.loading

    private let checks: PhoneOwnCarChecks
    private var openFacts: OpenCodeFacts?
    private var openTests: OpenTestResults?
    private var openRecalls: OpenRecalls?

    init(phone: OttoPhone) {
        checks = phone.carChecks
    }

    func showCodeFacts(_ car: GarageShown.Car, code: String) {
        guard openFacts == nil, let source = car.source else { return }
        codeFacts = .loading
        openFacts = checks.openCodeFacts(car: source, code: code) { [weak self] in self?.codeFacts = CodeFacts(view: $0) }
    }

    func showOwnTests(_ car: GarageShown.Car) {
        guard openTests == nil, let source = car.source else { return }
        ownTests = .reading
        canReadTestsAgain = false
        openTests = checks.openTestResults(car: source) { [weak self] view, canReadAgain in
            self?.ownTests = OwnTests(view: view)
            self?.canReadTestsAgain = canReadAgain.boolValue
        }
    }

    func showRecalls(_ car: GarageShown.Car) {
        guard openRecalls == nil, let source = car.source else { return }
        recalls = .loading
        openRecalls = checks.openRecalls(car: source) { [weak self] in self?.recalls = CarRecalls(view: $0) }
    }

    func inFront(_ on: Bool) {
        openFacts?.inFront(on: on)
        openTests?.inFront(on: on)
    }

    func leave() {
        openFacts?.close()
        openTests?.close()
        openRecalls?.close()
        openFacts = nil
        openTests = nil
        openRecalls = nil
    }

    func readTestsAgain() {
        openTests?.readAgain()
    }

    func tryRecallsAgain() {
        openRecalls?.tryAgain()
    }

    func leakFluids(_ car: GarageShown.Car) -> [LeakFluid] {
        car.source.map { checks.leakCheck(car: $0).map(LeakFluid.init(view:)) } ?? []
    }

    func port(_ car: GarageShown.Car?) -> PortSpot {
        PortSpot(view: checks.port(car: car?.source))
    }
}
