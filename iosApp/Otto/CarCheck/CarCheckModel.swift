import Combine
import OttoShared

final class CarCheckModel: ObservableObject {
    @Published private(set) var shown = CheckShown.start

    private let check: PhoneCarCheck
    private var watch: CallWatch?

    init(phone: OttoPhone) {
        check = phone.carCheck
        watch = check.watch { [weak self] view in
            self?.shown = CheckShown(view: view)
        }
    }

    func type(_ text: String) {
        check.type(text: text)
    }

    func pick(_ reason: CheckShown.Reason) {
        switch reason {
        case .buying: check.pick(reason: GuestReason.buying)
        case .friend: check.pick(reason: GuestReason.friend_)
        case .other: check.pick(reason: GuestReason.other)
        }
    }

    func lookUp() {
        check.lookUp()
    }

    func lookUpAgain() {
        check.lookUpAgain()
    }

    func fixVin() {
        check.fixVin()
    }

    func keepVin() {
        check.keepVin()
    }

    func askReportsAgain() {
        check.askReportsAgain()
    }

    func startOver() {
        check.startOver()
    }

    func read() {
        check.read()
    }

    func closeNotice() {
        check.closeNotice()
    }
}
