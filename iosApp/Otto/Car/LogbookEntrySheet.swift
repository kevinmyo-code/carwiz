import SwiftUI

struct LogbookEntry {
    enum Work {
        case written(String)
        case listed(String)
    }

    var day = Date()
    var work = Work.written("")
    var mileage = ""
    var cost = ""
    var doneBy = ""
    var note = ""
    var fixCode: String?
    var fixKind: String?

    var words: String {
        get {
            guard case let .written(words) = work else { return "" }
            return words
        }
        set { work = .written(newValue) }
    }

    var hasDetails: Bool {
        !(cost.isEmpty && doneBy.isEmpty && note.isEmpty)
    }
}

struct LogbookEntrySheet: View {
    enum Purpose {
        case add
        case serviceDone(item: String, mileage: String)
        case edit(LogbookEntry)
    }

    let purpose: Purpose
    let distanceSymbol: String
    let wrongFields: (LogbookEntry) -> Set<String>
    let onSave: (LogbookEntry) -> Void
    let onDismiss: () -> Void
    let problems: [FixProblem]
    @State private var entry: LogbookEntry
    @State private var detailed: Bool

    init(
        purpose: Purpose,
        distanceSymbol: String,
        wrongFields: @escaping (LogbookEntry) -> Set<String>,
        onSave: @escaping (LogbookEntry) -> Void,
        onDismiss: @escaping () -> Void,
        problems: [FixProblem] = []
    ) {
        self.purpose = purpose
        self.distanceSymbol = distanceSymbol
        self.wrongFields = wrongFields
        self.onSave = onSave
        self.onDismiss = onDismiss
        self.problems = problems
        _entry = State(initialValue: purpose.start)
        _detailed = State(initialValue: purpose.start.hasDetails)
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
            if case .written = entry.work {
                Field(label: "What was done", text: $entry.words, placeholder: "Oil change, new belt", capitals: .sentences)
            }
            Field(label: "Mileage", text: $entry.mileage, keyboard: .numberPad, unit: distanceSymbol, wrong: wrong.contains("Mileage") ? "Type the mileage as a whole number." : nil)
            if case .add = purpose, !problems.isEmpty {
                FixChoice(problems: problems, entry: $entry)
            }
            if detailed {
                Field(label: LogbookWords.costLabel, text: $entry.cost, keyboard: .decimalPad, wrong: wrong.contains("Cost") ? "Type the cost as an amount, such as 62.50." : nil)
                Field(label: LogbookWords.doneBy, text: $entry.doneBy, placeholder: "A shop, or me", wrong: wrong.contains("DoneBy") ? "Keep it to 60 characters." : nil)
                Field(label: LogbookWords.note, text: $entry.note, placeholder: "Oil grade, parts, anything to remember", capitals: .sentences, wrong: wrong.contains("Note") ? "Keep it to 500 characters." : nil)
            } else {
                TextButton(text: LogbookWords.moreDetails) { detailed = true }
            }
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
        case let .serviceDone(item, mileage): LogbookEntry(work: .listed(item), mileage: mileage)
        case let .edit(start): start
        }
    }

    var title: String {
        switch self {
        case .add: "New entry"
        case let .serviceDone(item, _): CarLogWords.item(item)
        case .edit: "Edit entry"
        }
    }

    var save: String {
        switch self {
        case .add: "Save to logbook"
        case .serviceDone: MaintenanceWords.logIt
        case .edit: "Save changes"
        }
    }

    var dayHelp: String? {
        switch self {
        case .add, .serviceDone: "Starts on today. Change it if the work was done earlier."
        case .edit: nil
        }
    }
}
