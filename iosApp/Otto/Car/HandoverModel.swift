import Combine
import Foundation
import OttoShared

final class HandoverModel: ObservableObject {
    @Published private(set) var taking: Taking?
    @Published private var given: Giving?

    private let handover: PhoneHandover
    private var watches: [CallWatch] = []

    init(phone: OttoPhone) {
        handover = phone.handover
        watches = [
            handover.watchGiving { [weak self] in self?.given = $0.map(Giving.init(view:)) },
            handover.watchTaking { [weak self] in self?.taking = $0.map(Taking.init(view:)) },
        ]
    }

    deinit {
        watches.forEach { $0.stop() }
    }

    var added: String? {
        guard case let .added(car) = taking else { return nil }
        return car
    }

    func takeActions(callLive: Bool) -> TakeActions {
        TakeActions(onAdd: callLive ? nil : handover.add, onTryAgain: handover.openAgain, onClose: handover.close)
    }

    func giving(_ car: String) -> Giving {
        guard let given, given.car == car else { return Giving(car: car) }
        return given
    }

    func giveActions(_ car: String, onDelete: (() -> Void)?) -> GiveActions {
        GiveActions(
            onLook: { [handover] in handover.look(car: car) },
            onMake: { [handover] in handover.send(car: car) },
            onCancel: { [handover] in handover.cancel(car: car) },
            onDelete: onDelete
        )
    }

    func opened(_ url: URL) -> Bool {
        handover.opened(url: url.absoluteString)
    }

    func close() {
        handover.close()
    }
}
