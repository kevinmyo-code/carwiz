struct MemoryActions {
    typealias Done = (_ problem: MemoryProblem?) -> Void

    let onForget: (MemoryShown.Row) -> Void
    let onForgetEverything: () -> Void
    let onUndo: (MemoryShown.Undo) -> Void
    let onUndoGone: (MemoryShown.Undo) -> Void
    let learn: (_ text: String, _ car: String?, _ done: @escaping Done) -> Void
    let readsName: (String) -> Bool
    let saveName: (String) -> Void
    let pick: (_ choice: MemoryShown.Choice, _ done: @escaping Done) -> Void
    let readsBudget: (String) -> Bool
    let saveBudget: (_ typed: String, _ done: @escaping Done) -> Void
    let readsShop: (_ name: String, _ place: String) -> Bool
    let saveShop: (_ name: String, _ place: String, _ done: @escaping Done) -> Void
    let onForgetAnswer: (MemoryShown.Answer) -> Void
}

extension MemoryActions {
    static let ignored = MemoryActions(
        onForget: { _ in },
        onForgetEverything: {},
        onUndo: { _ in },
        onUndoGone: { _ in },
        learn: { _, _, _ in },
        readsName: { _ in true },
        saveName: { _ in },
        pick: { _, _ in },
        readsBudget: { _ in true },
        saveBudget: { _, _ in },
        readsShop: { _, _ in true },
        saveShop: { _, _, _ in },
        onForgetAnswer: { _ in }
    )
}

struct RememberedCar: Identifiable {
    let id: String
    let name: String
}
