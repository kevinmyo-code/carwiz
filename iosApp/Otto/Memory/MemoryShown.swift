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
        let profile: [Row]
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
    let remembers: Bool
    let failed: Bool
    let undo: Undo?

    static let loading = MemoryShown(shelf: .loading, remembers: true, failed: false, undo: nil)
}

extension MemoryShown {
    init(page: MemoryPageView) {
        shelf = MemoryShown.shelf(page.shelf)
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
                profile: kept.profile.map(row),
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

    private static func label(_ tag: MemoryTagView) -> String? {
        if tag is OpenIssueTagView {
            return Words.memoryIssueOpen
        }
        if tag is ClosedIssueTagView {
            return Words.memoryIssueClosed
        }
        if tag is HandsOnTagView {
            return Words.memoryProfileHandsOn
        }
        if tag is ToolsTagView {
            return Words.memoryProfileTools
        }
        if tag is AnswersTagView {
            return Words.memoryProfileAnswers
        }
        if tag is RepairsTagView {
            return Words.memoryProfileRepairs
        }
        if tag is BudgetTagView {
            return Words.memoryProfileBudget
        }
        if tag is ShopTagView {
            return Words.memoryProfileShop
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

extension MemoryShown {
    static let screenshots: [String: MemoryShown] = [
        "memory": MemoryShown(shelf: .kept(fixedKept), remembers: true, failed: false, undo: nil),
        "forgotten": MemoryShown(shelf: .kept(fixedKeptAfterForget), remembers: true, failed: false, undo: Undo(id: 1, shownFor: 3600, source: nil)),
    ]

    private static let fixedCall: Double = 1_796_893_200

    private static let fixedKept = Kept(
        empty: false,
        profile: [
            Row(id: "p1", text: "Does their own repairs", label: Words.memoryProfileHandsOn, source: nil),
        ],
        aboutYou: [
            Row(id: "u1", text: "Drives the highway to work", label: nil, source: nil),
            Row(id: "u2", text: "Tows a small trailer in summer", label: nil, source: nil),
        ],
        cars: [],
        notes: [
            Row(id: "n1", text: "Asked why the car shakes above 60 on the highway", label: callStart(fixedCall), source: nil),
        ],
        unread: [
            Unread(id: "r1", words: unreadWords(fixedCall + 86400, waiting: true)),
        ]
    )

    private static let fixedKeptAfterForget = Kept(
        empty: false,
        profile: fixedKept.profile,
        aboutYou: fixedKept.aboutYou.filter { $0.id != "u2" },
        cars: fixedKept.cars,
        notes: fixedKept.notes,
        unread: fixedKept.unread
    )
}
