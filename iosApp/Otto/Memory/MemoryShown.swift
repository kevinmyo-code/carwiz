import Foundation
import OttoShared

struct MemoryShown {
    enum Shelf {
        case loading
        case unreadable
        case kept(Kept)
    }

    struct Kept {
        let empty: Bool
        let answers: [Answer]
        let aboutYou: [Row]
        let cars: [Car]
        let notes: [Row]
        let unread: [Unread]
    }

    struct Car: Identifiable {
        let id: String
        let name: String?
        let rows: [Row]
    }

    enum Slot: String {
        case handsOn = "HandsOn"
        case tools = "Tools"
        case answerStyle = "AnswerStyle"
        case fixPreference = "FixPreference"
        case repairBudget = "RepairBudget"
        case preferredShop = "PreferredShop"
    }

    struct Answer {
        let slot: Slot
        var text: String? = nil
        var choices: [Choice] = []
        var budget: Int? = nil
        var shop: String? = nil
        var shopPlace: String? = nil
        var source: ProfileSlotView? = nil
    }

    struct Choice: Identifiable {
        let id: String
        let text: String
        let picked: Bool
        let source: ProfileChoiceView?
    }

    struct Row: Identifiable {
        let id: String
        let text: String
        let label: String?
        let source: MemoryRowView?
    }

    struct Unread: Identifiable {
        let id: String
        let words: String
    }

    struct Undo {
        let id: Int64
        let shownFor: Double
        let source: UndoView?
    }

    let shelf: Shelf
    let name: String?
    let remembers: Bool
    let failed: Bool
    let undo: Undo?

    static let loading = MemoryShown(shelf: .loading, name: nil, remembers: true, failed: false, undo: nil)
}

extension MemoryShown {
    func answer(_ slot: Slot) -> Answer? {
        guard case let .kept(kept) = shelf else { return nil }
        return kept.answers.first { $0.slot == slot }
    }

    init(page: MemoryPageView) {
        shelf = MemoryShown.shelf(page.shelf)
        name = page.userName
        remembers = page.remembers
        failed = page.failed
        undo = page.undo.map { Undo(id: $0.id, shownFor: $0.shownForSeconds, source: $0) }
    }

    private static func shelf(_ shelf: MemoryShelfView) -> Shelf {
        if shelf is MemoryUnreadableView {
            return .unreadable
        }
        guard let kept = shelf as? MemoryKeptView else { return .loading }
        return .kept(
            Kept(
                empty: kept.empty,
                answers: kept.profile.map(answer),
                aboutYou: kept.aboutYou.map(row),
                cars: kept.cars.map { Car(id: $0.key, name: $0.name, rows: $0.rows.map(row)) },
                notes: kept.notes.map(row),
                unread: kept.unread.map(unreadRow)
            )
        )
    }

    private static func row(_ row: MemoryRowView) -> Row {
        Row(id: row.key, text: row.text, label: label(row.tag), source: row)
    }

    private static func answer(_ view: ProfileSlotView) -> Answer {
        guard let slot = Slot(rawValue: view.key) else {
            preconditionFailure("no profile slot named \(view.key)")
        }
        return Answer(
            slot: slot,
            text: view.answer,
            choices: view.choices.map { Choice(id: $0.key, text: $0.words, picked: $0.picked, source: $0) },
            budget: view.budget?.intValue,
            shop: view.shop,
            shopPlace: view.shopPlace,
            source: view
        )
    }

    private static func label(_ tag: MemoryTagView) -> String? {
        if tag is OpenIssueTagView {
            return Words.memoryIssueOpen
        }
        if tag is ClosedIssueTagView {
            return Words.memoryIssueClosed
        }
        return (tag as? CallNoteTagView).map { note in
            [callStart(note.callSeconds), note.carName].compactMap { $0 }.joined(separator: " · ")
        }
    }

    private static func unreadRow(_ call: UnreadCallView) -> Unread {
        Unread(id: call.key, words: unreadWords(call.callSeconds, waiting: call.waiting))
    }

    private static func unreadWords(_ seconds: Double, waiting: Bool) -> String {
        let start = callStart(seconds)
        return waiting ? Words.memoryUnreadWaiting(start) : Words.memoryUnreadFailed(start)
    }
}
