import SwiftUI

struct CheckVinField: View {
    let text: String
    let onChange: (String) -> Void
    let help: String
    let wrong: String?
    @State private var typed: String

    init(text: String, onChange: @escaping (String) -> Void, help: String, wrong: String?) {
        self.text = text
        self.onChange = onChange
        self.help = help
        self.wrong = wrong
        _typed = State(initialValue: text)
    }

    var body: some View {
        Field(
            label: Words.detailVin,
            text: edited,
            capitals: .characters,
            keyboard: .asciiCapable,
            help: help,
            wrong: wrong,
            face: .code
        )
        .onChange(of: text) { _, now in
            typed = now
        }
    }

    private var edited: Binding<String> {
        Binding(
            get: { typed },
            set: { now in
                guard now != typed else { return }
                typed = now
                onChange(now)
            }
        )
    }
}
