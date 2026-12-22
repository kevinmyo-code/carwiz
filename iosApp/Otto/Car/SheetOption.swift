import OttoShared

struct SheetOption: Identifiable {
    let code: String?
    let name: String

    var id: String {
        [code, name].compactMap { $0 }.joined(separator: " ")
    }
}

extension SheetOption {
    init(view: FactoryOptionView) {
        code = view.code
        name = view.name
    }
}
