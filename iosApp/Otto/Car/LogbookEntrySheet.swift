import SwiftUI

struct LogbookEntry {
    var day = Date()
    var work = ""
    var mileage = ""
}

struct LogbookEntrySheet: View {
    let distanceSymbol: String
    let wrongFields: (LogbookEntry) -> Set<String>
    let onSave: (LogbookEntry) -> Void
    let onDismiss: () -> Void
    @State private var entry = LogbookEntry()

    var body: some View {
        let wrong = wrongFields(entry)
        Sheet(title: "New entry", label: "Logbook", onDismiss: onDismiss) {
            VStack(alignment: .leading, spacing: OttoSpace.near) {
                OttoText("Date", .label, color: OttoColors.muted)
                    .accessibilityHidden(true)
                DatePicker("Date", selection: $entry.day, in: ...Date(), displayedComponents: .date)
                    .labelsHidden()
                    .tint(OttoColors.ink)
                OttoText("Starts on today. Change it if the work was done earlier.", .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
            Field(label: "What was done", text: $entry.work, placeholder: "Oil change, new belt, who did the work", capitals: .sentences)
            Field(label: "Mileage", text: $entry.mileage, keyboard: .numberPad, unit: distanceSymbol, wrong: wrong.contains("Mileage") ? "Type the mileage as a whole number." : nil)
        } buttons: {
            TonalButton(text: "Cancel", action: onDismiss)
            SolidButton(text: "Save to logbook", enabled: wrong.isEmpty) { onSave(entry) }
        }
    }
}
