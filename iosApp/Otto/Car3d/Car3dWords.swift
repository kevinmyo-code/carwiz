enum Car3dWords {
    struct Spot: Identifiable {
        let id: String
        let name: String
    }

    static let spots = [
        Spot(id: "front-left", name: Words.car3dFrontLeft),
        Spot(id: "front-right", name: Words.car3dFrontRight),
        Spot(id: "rear-left", name: Words.car3dRearLeft),
        Spot(id: "rear-right", name: Words.car3dRearRight),
        Spot(id: "hood", name: Words.car3dHood),
        Spot(id: "windshield", name: Words.car3dWindshield),
        Spot(id: "headlight-left", name: Words.car3dHeadlightLeft),
        Spot(id: "headlight-right", name: Words.car3dHeadlightRight),
        Spot(id: "tail-left", name: Words.car3dTailLeft),
        Spot(id: "tail-right", name: Words.car3dTailRight),
    ]

    static func spot(_ id: String) -> String {
        guard let spot = spots.first(where: { $0.id == id }) else {
            preconditionFailure("no words for the spot \(id)")
        }
        return spot.name
    }

    static func paint(_ paint: CarPaint) -> String {
        guard let name = paints[paint.id] else {
            preconditionFailure("no words for the paint \(paint.id)")
        }
        return name
    }

    private static let paints = [
        "Black": Words.car3dPaintBlack,
        "White": Words.car3dPaintWhite,
        "Silver": Words.car3dPaintSilver,
        "DeepRed": Words.car3dPaintDeepRed,
        "DarkBlue": Words.car3dPaintDarkBlue,
        "ForestGreen": Words.car3dPaintForestGreen,
        "Orange": Words.car3dPaintOrange,
    ]
}
