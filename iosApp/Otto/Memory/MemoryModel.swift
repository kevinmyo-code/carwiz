import Combine
import OttoShared

final class MemoryModel: ObservableObject {
    @Published private(set) var shown = MemoryShown.loading
    @Published private(set) var remembers: Bool

    private let phone: OttoPhone
    private var open: OpenMemory?

    init(phone: OttoPhone) {
        self.phone = phone
        remembers = phone.remembers
    }

    func remember(_ on: Bool) {
        phone.remember(on: on)
        remembers = on
    }

    func show() {
        guard open == nil else { return }
        open = phone.openMemory { [weak self] page in
            self?.shown = MemoryShown(page: page)
        }
    }

    func leave() {
        open?.close()
        open = nil
        shown = .loading
    }

    func forget(_ row: MemoryShown.Row) {
        guard let source = row.source else { return }
        open?.forget(row: source)
    }

    func undo(_ undo: MemoryShown.Undo) {
        guard let source = undo.source else { return }
        open?.undo(shown: source)
    }

    func undoGone(_ undo: MemoryShown.Undo) {
        guard let source = undo.source else { return }
        open?.undoGone(shown: source)
    }

    func forgetEverything() {
        open?.forgetEverything()
    }
}
