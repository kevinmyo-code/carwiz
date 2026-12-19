import SwiftUI

struct LogbookEntry {
    var day = Date()
    var work = ""
    var mileage = ""
}

struct LogbookEntrySheet: View {
    enum Purpose {
        case add
        case edit(LogbookEntry)
    }

    let purpose: Purpose
    let distanceSymbol: String
    let wrongFields: (LogbookEntry) -> Set<String>
    let onSave: (LogbookEntry) -> Void
    let onDismiss: () -> Void
    @State private var entry: LogbookEntry

    init(purpose: Purpose, distanceSymbol: String, wrongFields: @escaping (LogbookEntry) -> Set<String>, onSave: @escaping (LogbookEntry) -> Void, onDismiss: @escaping () -> Void) {
        self.purpose = purpose
        self.distanceSymbol = distanceSymbol
        self.wrongFields = wrongFields
        self.onSave = onSave
        self.onDismiss = onDismiss
        _entry = State(initialValue: purpose.start)
    }

    var body: some View {
        let wrong = wrongFields(entry)
        Sheet(title: purpose.title, label: "Logbook", onDismiss: onDismiss) {
            VStack(alignment: .leading, spacing: OttoSpace.near) {
                OttoText("Date", .label, color: OttoColors.muted)
                    .accessibilityHidden(true)
                DatePicker("Date", selection: $entry.day, in: ...Date(), displayedComponents: .date)
                    .labelsHidden()
                    .tint(OttoColors.ink)
                if let help = purpose.dayHelp {
                    OttoText(help, .small, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            Field(label: "What was done", text: $entry.work, placeholder: "Oil change, new belt, who did the work", capitals: .sentences)
            Field(label: "Mileage", text: $entry.mileage, keyboard: .numberPad, unit: distanceSymbol, wrong: wrong.contains("Mileage") ? "Type the mileage as a whole number." : nil)
        } buttons: {
            TonalButton(text: "Cancel", action: onDismiss)
            SolidButton(text: purpose.save, enabled: wrong.isEmpty) { onSave(entry) }
        }
    }
}

private extension LogbookEntrySheet.Purpose {
    var start: LogbookEntry {
        switch self {
        case .add: LogbookEntry()
        case let .edit(start): start
        }
    }

    var title: String {
        switch self {
        case .add: "New entry"
        case .edit: "Edit entry"
        }
    }

    var save: String {
        switch self {
        case .add: "Save to logbook"
        case .edit: "Save changes"
        }
    }

    var dayHelp: String? {
        switch self {
        case .add: "Starts on today. Change it if the work was done earlier."
        case .edit: nil
        }
    }
}
