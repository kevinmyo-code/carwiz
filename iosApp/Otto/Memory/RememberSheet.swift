import SwiftUI

struct RememberSheet: View {
    let cars: [RememberedCar]
    let learn: (_ text: String, _ car: String?, _ done: @escaping MemoryActions.Done) -> Void
    let onSaved: () -> Void
    let onDismiss: () -> Void
    @State private var text = ""
    @State private var about: String?
    @State private var problem: MemoryProblem?

    var body: some View {
        Sheet(title: Words.rememberAdd, onDismiss: onDismiss) {
            Field(label: Words.rememberWhat, text: $text, capitals: .sentences, axis: .vertical)
            MemoryProblemLine(problem: problem)
            if !cars.isEmpty {
                VStack(alignment: .leading, spacing: OttoSpace.near) {
                    OttoText(Words.rememberAbout, .label, color: OttoColors.muted)
                    ChipFlow(spacing: OttoSpace.near) {
                        PickChip(text: Words.rememberAboutYou, on: about == nil) { about = nil }
                        ForEach(cars) { car in
                            PickChip(text: car.name, on: about == car.id) { about = car.id }
                        }
                    }
                }
            }
        } buttons: {
            TonalButton(text: Words.cancel, action: onDismiss)
            SolidButton(text: Words.save, enabled: written) { learn(text, about, ended) }
        }
        .onChange(of: [text, about]) { problem = nil }
    }

    private var written: Bool {
        !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    private func ended(_ end: MemoryProblem?) {
        if let end {
            problem = end
        } else {
            onSaved()
        }
    }
}
