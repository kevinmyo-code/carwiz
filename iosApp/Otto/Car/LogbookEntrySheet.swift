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
    let mileageTooHigh: (String) -> Bool
    let onSave: (LogbookEntry) -> Void
    let onDismiss: () -> Void
    let problems: [FixProblem]
    @State private var entry: LogbookEntry
    @State private var detailed: Bool

    init(
        purpose: Purpose,
        distanceSymbol: String,
        wrongFields: @escaping (LogbookEntry) -> Set<String>,
        mileageTooHigh: @escaping (String) -> Bool,
        onSave: @escaping (LogbookEntry) -> Void,
        onDismiss: @escaping () -> Void,
        problems: [FixProblem]
    ) {
        self.purpose = purpose
        self.distanceSymbol = distanceSymbol
        self.wrongFields = wrongFields
        self.mileageTooHigh = mileageTooHigh
        self.onSave = onSave
        self.onDismiss = onDismiss
        self.problems = problems
        _entry = State(initialValue: purpose.start)
        _detailed = State(initialValue: purpose.start.hasDetails)
    }

    var body: some View {
        let wrong = wrongFields(entry)
        Sheet(title: purpose.title, label: Words.logbook, onDismiss: onDismiss) {
            VStack(alignment: .leading, spacing: OttoSpace.near) {
                OttoText(Words.logbookDate, .label, color: OttoColors.muted)
                    .accessibilityHidden(true)
                DatePicker(Words.logbookDate, selection: $entry.day, in: ...Date(), displayedComponents: .date)
                    .labelsHidden()
                    .tint(OttoColors.ink)
                if let help = purpose.dayHelp {
                    OttoText(help, .small, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            if case .written = entry.work {
                Field(label: Words.logbookWork, text: $entry.words, placeholder: Words.logbookWorkHint, capitals: .sentences)
            }
            Field(label: Words.logbookMileage, text: $entry.mileage, keyboard: .numberPad, unit: distanceSymbol, help: mileageTooHigh(entry.mileage) ? MaintenanceWords.odometerFarAbove : nil, wrong: wrong.contains("Mileage") ? Words.logbookMileageWrong : nil)
            if purpose.linksFix, !problems.isEmpty {
                FixChoice(problems: problems, entry: $entry)
            }
            if detailed {
                Field(label: LogbookWords.costLabel, text: $entry.cost, keyboard: .decimalPad, wrong: wrong.contains("Cost") ? Words.logbookCostWrong : nil)
                Field(label: LogbookWords.doneBy, text: $entry.doneBy, placeholder: Words.logbookDoneByHint, wrong: wrong.contains("DoneBy") ? Words.logbookDoneByWrong : nil)
                Field(label: LogbookWords.note, text: $entry.note, placeholder: Words.logbookNoteHint, capitals: .sentences, wrong: wrong.contains("Note") ? Words.logbookNoteWrong : nil)
            } else {
                TextButton(text: LogbookWords.moreDetails) { detailed = true }
                    .padding(.leading, -OttoSpace.row)
            }
        } buttons: {
            TonalButton(text: Words.cancel, action: onDismiss)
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
        case .add: Words.logbookNewEntry
        case let .serviceDone(item, _): CarLogWords.item(item)
        case .edit: Words.entryEdit
        }
    }

    var save: String {
        switch self {
        case .add: Words.logbookSave
        case .serviceDone: MaintenanceWords.logIt
        case .edit: Words.entrySaveChanges
        }
    }

    var linksFix: Bool {
        switch self {
        case .add, .edit: true
        case .serviceDone: false
        }
    }

    var dayHelp: String? {
        switch self {
        case .add, .serviceDone: Words.logbookDateHelp
        case .edit: nil
        }
    }
}
