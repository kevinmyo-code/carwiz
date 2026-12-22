import SwiftUI

struct NameSheet: View {
    let known: Bool
    let reads: (String) -> Bool
    let onSave: (String) -> Void
    let onDismiss: () -> Void
    @State private var text: String

    init(name: String?, reads: @escaping (String) -> Bool, onSave: @escaping (String) -> Void, onDismiss: @escaping () -> Void) {
        known = name != nil
        self.reads = reads
        self.onSave = onSave
        self.onDismiss = onDismiss
        _text = State(initialValue: name ?? "")
    }

    var body: some View {
        let good = reads(text)
        AnswerSheet(title: Words.aboutYouName, onSave: good ? { onSave(text) } : nil, onRemove: known ? { onSave("") } : nil, onDismiss: onDismiss) {
            Field(label: Words.aboutYouName, text: $text, help: Words.aboutYouNameHelp, wrong: good ? nil : Words.aboutYouNameWrong)
        }
    }
}

struct ProfileSheet: View {
    let answer: MemoryShown.Answer
    let actions: MemoryActions
    let onSaved: () -> Void
    let onRemove: () -> Void
    let onDismiss: () -> Void
    @State private var picked: String?
    @State private var budget: String
    @State private var shop: String
    @State private var place: String
    @State private var problem: MemoryProblem?

    init(answer: MemoryShown.Answer, actions: MemoryActions, onSaved: @escaping () -> Void, onRemove: @escaping () -> Void, onDismiss: @escaping () -> Void) {
        self.answer = answer
        self.actions = actions
        self.onSaved = onSaved
        self.onRemove = onRemove
        self.onDismiss = onDismiss
        _picked = State(initialValue: answer.choices.first { $0.picked }?.id)
        _budget = State(initialValue: answer.budget.map { String($0) } ?? "")
        _shop = State(initialValue: answer.shop ?? "")
        _place = State(initialValue: answer.shopPlace ?? "")
    }

    var body: some View {
        AnswerSheet(title: answer.slot.words, onSave: save, onRemove: answer.text == nil ? nil : onRemove, onDismiss: onDismiss) {
            fields
            MemoryProblemLine(problem: problem)
        }
        .onChange(of: [picked, budget, shop, place]) { problem = nil }
    }

    @ViewBuilder
    private var fields: some View {
        switch answer.slot {
        case .handsOn, .tools, .answerStyle, .fixPreference:
            VStack(spacing: 0) {
                ForEach(Array(answer.choices.enumerated()), id: \.element.id) { index, choice in
                    OptionRow(title: choice.text, on: choice.id == picked, ruled: index > 0) { picked = choice.id }
                }
            }
        case .repairBudget:
            Field(label: Words.aboutYouBudgetField, text: $budget, keyboard: .numberPad, wrong: budgetWrong ? Words.aboutYouBudgetWrong : nil)
        case .preferredShop:
            Field(label: Words.aboutYouShopName, text: $shop)
            Field(label: Words.aboutYouShopPlace, text: $place)
        }
    }

    private var budgetWrong: Bool {
        !budget.isEmpty && !actions.readsBudget(budget)
    }

    private var save: (() -> Void)? {
        switch answer.slot {
        case .handsOn, .tools, .answerStyle, .fixPreference:
            guard let choice = answer.choices.first(where: { $0.id == picked }) else { return nil }
            return { actions.pick(choice, ended) }
        case .repairBudget:
            guard actions.readsBudget(budget) else { return nil }
            return { actions.saveBudget(budget, ended) }
        case .preferredShop:
            guard actions.readsShop(shop, place) else { return nil }
            return { actions.saveShop(shop, place, ended) }
        }
    }

    private func ended(_ end: MemoryProblem?) {
        if let end {
            problem = end
        } else {
            onSaved()
        }
    }
}

struct MemoryProblemLine: View {
    let problem: MemoryProblem?

    var body: some View {
        if let words = problem?.words {
            OttoText(words, .strong)
                .fixedSize(horizontal: false, vertical: true)
                .onAppear { AccessibilityNotification.Announcement(words).post() }
        }
    }
}

private struct AnswerSheet<Content: View>: View {
    let title: String
    let onSave: (() -> Void)?
    let onRemove: (() -> Void)?
    let onDismiss: () -> Void
    @ViewBuilder let content: Content

    var body: some View {
        Sheet(title: title, onDismiss: onDismiss) {
            content
            if let onRemove {
                TextButton(text: Words.aboutYouRemove, action: onRemove)
                    .padding(.leading, -OttoSpace.row)
            }
        } buttons: {
            TonalButton(text: Words.cancel, action: onDismiss)
            SolidButton(text: Words.save, enabled: onSave != nil) { onSave?() }
        }
    }
}
