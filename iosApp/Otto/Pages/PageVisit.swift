struct PageVisit {
    enum Turn {
        case forward
        case back
    }

    struct ID: Hashable {
        let number: Int
        let key: [String]
    }

    private(set) var screen: AppScreen
    private(set) var turn: Turn
    private var number: Int

    static let first = PageVisit(screen: .home, turn: .forward, number: 0)

    var id: ID {
        ID(number: number, key: screen.key)
    }

    mutating func go(to next: AppScreen, from shown: AppScreen) {
        if next.key != shown.key {
            number += 1
            turn = shown.leadsBack(to: next) ? .back : .forward
        }
        screen = next
    }

    func fallingBack(to shown: AppScreen) -> PageVisit {
        screen.key == shown.key ? self : PageVisit(screen: shown, turn: .back, number: number)
    }
}

extension PageVisit: Identifiable {}
