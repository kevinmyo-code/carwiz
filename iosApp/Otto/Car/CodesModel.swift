import Combine
import OttoShared

final class CodesModel: ObservableObject {
    @Published private(set) var step = CodesStep.idle

    private let phone: OttoPhone
    private var open: OpenCodes?
    private var start: CodesStart?

    init(phone: OttoPhone) {
        self.phone = phone
    }

    func startNext(_ start: CodesStart) {
        self.start = start
    }

    func show(_ car: GarageShown.Car) {
        guard open == nil, let source = car.source else { return }
        open = phone.openCodes(car: source) { [weak self] view in
            self?.step = CodesStep(view: view)
        }
        switch start {
        case .scan: scan()
        case .askToClear: askToClear()
        case nil: break
        }
        start = nil
    }

    func leave() {
        open?.close()
        open = nil
        step = .idle
    }

    func scan() {
        open?.scan()
    }

    func askToClear() {
        open?.askToClear()
    }

    func confirm() {
        open?.confirm()
    }

    func cancel() {
        open?.cancel()
    }
}
