import Combine
import OttoShared

final class PastCallsModel: ObservableObject {
    @Published private(set) var shown = PastCallsShown.loading

    private var open: OpenPastCalls?

    init(phone: OttoPhone) {
        open = phone.openPastCalls { [weak self] page in
            self?.shown = PastCallsShown(page: page)
        }
    }

    func delete(_ call: PastCallsShown.Call) {
        guard let source = call.source else { return }
        open?.delete(call: source)
    }

    func deleteAll() {
        open?.deleteAll()
    }

    func rate(_ ask: PastCallsShown.RateAsk, _ rating: CallRating) {
        guard let source = ask.source else { return }
        open?.rate(ask: source, rating: rating)
    }

    func toastGone(_ toast: PastCallsShown.Toast) {
        guard let source = toast.source else { return }
        open?.toastGone(toast: source)
    }
}
