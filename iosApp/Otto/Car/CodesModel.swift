import Combine
import OttoShared

final class CodesModel: ObservableObject {
    @Published private(set) var step = CodesStep.idle

    private let phone: OttoPhone
    private var open: OpenCodes?

    init(phone: OttoPhone) {
        self.phone = phone
    }

    func show(_ car: GarageShown.Car) {
        guard open == nil, let source = car.source else { return }
        open = phone.openCodes(car: source) { [weak self] view in
            self?.step = CodesStep(view: view)
        }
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
