enum Car3dWords {
    static func title(_ build: Car3dShown.Build) -> String {
        switch build {
        case .sending: Words.buildSending
        case .building: Words.buildBuilding
        case .fetching: Words.buildFetching
        case .stopped: Words.buildStopped
        }
    }

    static func line(_ build: Car3dShown.Build) -> String? {
        switch build {
        case let .sending(sent, of): Words.buildSendingLine(sent, of)
        case .building: Words.buildBuildingLine
        case .fetching: nil
        case let .stopped(reason, _): stopped(reason)
        }
    }

    static func side(_ side: Car3dStage.Side) -> String {
        switch side {
        case .front: Words.car3dViewFront
        case .driver: Words.car3dViewDriver
        case .back: Words.car3dViewBack
        case .passenger: Words.car3dViewPassenger
        }
    }

    static func spot(_ id: String) -> String {
        guard let name = spots[id] else {
            preconditionFailure("no words for the spot \(id)")
        }
        return name
    }

    private static func stopped(_ reason: String) -> String {
        guard let words = reasons[reason] else {
            preconditionFailure("no words for a build that stopped with \(reason)")
        }
        return words
    }

    private static let spots = [
        "front-left": Words.car3dFrontLeft,
        "front-right": Words.car3dFrontRight,
        "rear-left": Words.car3dRearLeft,
        "rear-right": Words.car3dRearRight,
        "hood": Words.car3dHood,
        "windshield": Words.car3dWindshield,
        "headlight-left": Words.car3dHeadlightLeft,
        "headlight-right": Words.car3dHeadlightRight,
        "tail-left": Words.car3dTailLeft,
        "tail-right": Words.car3dTailRight,
    ]

    private static let reasons = [
        "PhotosNotRead": Words.buildPhotosUnreadable,
        "NotSaved": Words.buildNotSaved,
        "AppCheck": Words.buildAppCheck,
        "OneAtATime": Words.buildOneAtATime,
        "DailyLimit": Words.buildDailyLimit,
        "EveryoneLimit": Words.buildEveryoneLimit,
        "NotSetUp": Words.buildNotSetUp,
        "Over": Words.buildOver,
        "Gone": Words.buildOver,
        "NoAnswer": Words.buildNoAnswer,
        "PhotosUnreadable": Words.buildPhotosUnreadable,
        "TooFewPhotosPlaced": Words.buildTooFewPhotos,
        "NoCarFound": Words.buildNoCar,
        "CarNotSeparated": Words.buildNotSeparated,
        "FrontNotKnown": Words.buildFront,
        "BuilderBroke": Words.buildBroke,
    ]
}
