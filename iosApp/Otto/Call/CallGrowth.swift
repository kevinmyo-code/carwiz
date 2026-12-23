import Foundation

struct CallPlace: Equatable {
    let bounds: CGRect
    let corner: CGFloat
    let dial: CGRect?
}

struct CallGrowth: Equatable {
    let progress: Double
    let from: CallPlace?

    static let open = CallGrowth(progress: 1, from: nil)

    init(progress: Double, from: CallPlace?) {
        self.progress = min(max(progress, 0), 1)
        self.from = from
    }

    var cover: Double {
        from == nil ? progress : min(1, moved / CallGrowth.coversBy)
    }

    var rest: Double {
        guard from != nil else { return 1 }
        let start = OttoMotion.callRestAfter / OttoMotion.callOpen
        return min(max((progress - start) / (1 - start), 0), 1)
    }

    var dialShown: Double {
        from?.dial == nil ? rest : 1
    }

    var corner: CGFloat {
        guard let from else { return 0 }
        return from.corner * (1 - moved)
    }

    func block(in room: CGRect) -> CGRect {
        guard let from else { return room }
        return CallGrowth.between(from.bounds, room, moved)
    }

    func dial(at home: CGRect) -> CGRect {
        guard let start = from?.dial else { return home }
        return CallGrowth.between(start, home, moved)
    }

    private var moved: Double {
        FastOutSlowIn.value(progress)
    }

    private static func between(_ start: CGRect, _ end: CGRect, _ share: Double) -> CGRect {
        func mix(_ a: CGFloat, _ b: CGFloat) -> CGFloat { a + (b - a) * share }
        return CGRect(x: mix(start.minX, end.minX), y: mix(start.minY, end.minY), width: mix(start.width, end.width), height: mix(start.height, end.height))
    }

    private static let coversBy = 0.1
}
