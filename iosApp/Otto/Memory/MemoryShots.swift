import SwiftUI

enum MemoryShots {
    static func named(_ name: String) -> AnyView? {
        switch name {
        case "memory": AnyView(screen(kept))
        case "forgotten": AnyView(screen(forgotten))
        case "memory-none": AnyView(screen(empty))
        case "memory-name": AnyView(screen(kept, asking: .aboutYou(.name)))
        case "memory-repairs": AnyView(screen(kept, asking: .aboutYou(.answer(.fixPreference))))
        case "memory-budget": AnyView(screen(kept, asking: .aboutYou(.answer(.repairBudget))))
        case "memory-add": AnyView(screen(kept, asking: .remember))
        default: nil
        }
    }

    private static func screen(_ shown: MemoryShown, asking: MemoryScreen.Asking? = nil) -> MemoryScreen {
        MemoryScreen(shown: shown, cars: [RememberedCar(id: "c1", name: "Daily driver"), RememberedCar(id: "c2", name: "Weekend car")], synced: false, savedShownFor: 3600, actions: .ignored, onBack: {}, startsAsking: asking)
    }

    private static let kept = MemoryShown(shelf: .kept(fixedKept(facts: facts)), name: "Sam", remembers: true, failed: false, undo: nil)

    private static let forgotten = MemoryShown(shelf: .kept(fixedKept(facts: [facts[0]])), name: "Sam", remembers: true, failed: false, undo: MemoryShown.Undo(id: 1, shownFor: 3600, source: nil))

    private static let empty = MemoryShown(
        shelf: .kept(MemoryShown.Kept(empty: true, answers: answers.map { MemoryShown.Answer(slot: $0.slot) }, aboutYou: [], cars: [], notes: [], unread: [])),
        name: nil,
        remembers: true,
        failed: false,
        undo: nil
    )

    private static let call: Double = 1_796_893_200

    private static let facts = [
        MemoryShown.Row(id: "u1", text: "Drives the highway to work", label: nil, source: nil),
        MemoryShown.Row(id: "u2", text: "Tows a small trailer in summer", label: nil, source: nil),
    ]

    private static let answers = [
        MemoryShown.Answer(slot: .handsOn, text: "Does their own repairs"),
        MemoryShown.Answer(slot: .tools),
        MemoryShown.Answer(slot: .answerStyle),
        MemoryShown.Answer(
            slot: .fixPreference,
            text: "Wants the cheapest fix",
            choices: [
                MemoryShown.Choice(id: "cheapest", text: "Wants the cheapest fix", picked: true, source: nil),
                MemoryShown.Choice(id: "lasting", text: "Wants the fix that lasts", picked: false, source: nil),
            ]
        ),
        MemoryShown.Answer(slot: .repairBudget, text: "Up to $500", budget: 500),
        MemoryShown.Answer(slot: .preferredShop),
    ]

    private static func fixedKept(facts: [MemoryShown.Row]) -> MemoryShown.Kept {
        MemoryShown.Kept(
            empty: false,
            answers: answers,
            aboutYou: facts,
            cars: [],
            notes: [MemoryShown.Row(id: "n1", text: "Asked why the car shakes above 60 on the highway", label: callStart(call), source: nil)],
            unread: [MemoryShown.Unread(id: "r1", words: Words.memoryUnreadWaiting(callStart(call + 86_400)))]
        )
    }
}
