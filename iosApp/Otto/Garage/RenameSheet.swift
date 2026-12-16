import SwiftUI

struct RenameSheet: View {
    let onRename: (String) -> Void
    let onDismiss: () -> Void
    @State private var name: String

    init(current: String, onRename: @escaping (String) -> Void, onDismiss: @escaping () -> Void) {
        self.onRename = onRename
        self.onDismiss = onDismiss
        _name = State(initialValue: current)
    }

    var body: some View {
        let trimmed = name.trimmingCharacters(in: .whitespaces)
        Sheet(title: AboutCarWords.renameTitle, onDismiss: onDismiss) {
            Field(label: "Name", text: $name)
        } buttons: {
            SecondButton(text: "Cancel", action: onDismiss)
            MainButton(text: "Save", enabled: !trimmed.isEmpty) { onRename(trimmed) }
        }
    }
}
