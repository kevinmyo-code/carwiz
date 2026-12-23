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

    var actions: MemoryActions {
        MemoryActions(
            onForget: forget,
            onForgetEverything: forgetEverything,
            onUndo: undo,
            onUndoGone: undoGone,
            learn: learn,
            readsName: readsName,
            saveName: saveName,
            pick: pick,
            readsBudget: readsBudget,
            saveBudget: saveBudget,
            readsShop: readsShop,
            saveShop: saveShop,
            onForgetAnswer: forgetAnswer
        )
    }

    private func forget(_ row: MemoryShown.Row) {
        guard let source = row.source else { return }
        open?.forget(row: source)
    }

    private func undo(_ undo: MemoryShown.Undo) {
        guard let source = undo.source else { return }
        open?.undo(shown: source)
    }

    private func undoGone(_ undo: MemoryShown.Undo) {
        guard let source = undo.source else { return }
        open?.undoGone(shown: source)
    }

    private func forgetEverything() {
        open?.forgetEverything()
    }

    private func learn(_ text: String, car: String?, done: @escaping MemoryActions.Done) {
        open?.learn(text: text, carKey: car) { done($0.map(MemoryProblem.init(key:))) }
    }

    private func readsName(_ typed: String) -> Bool {
        open?.readsName(typed: typed) ?? false
    }

    private func saveName(_ typed: String) {
        open?.saveName(typed: typed)
    }

    private func pick(_ choice: MemoryShown.Choice, done: @escaping MemoryActions.Done) {
        guard let source = choice.source else { return }
        open?.pick(choice: source) { done($0.map(MemoryProblem.init(key:))) }
    }

    private func readsBudget(_ typed: String) -> Bool {
        open?.readsBudget(typed: typed) ?? false
    }

    private func saveBudget(_ typed: String, done: @escaping MemoryActions.Done) {
        open?.saveBudget(typed: typed) { done($0.map(MemoryProblem.init(key:))) }
    }

    private func readsShop(_ name: String, place: String) -> Bool {
        open?.readsShop(name: name, place: place) ?? false
    }

    private func saveShop(_ name: String, place: String, done: @escaping MemoryActions.Done) {
        open?.saveShop(name: name, place: place) { done($0.map(MemoryProblem.init(key:))) }
    }

    private func forgetAnswer(_ answer: MemoryShown.Answer) {
        guard let source = answer.source else { return }
        open?.forgetAnswer(slot: source)
    }
}
