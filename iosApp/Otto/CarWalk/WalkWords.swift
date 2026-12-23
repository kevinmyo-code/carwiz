extension CarWalkShown.Ring.Name {
    var lap: Int {
        switch self {
        case .low: 1
        case .eye: 2
        case .high: 3
        }
    }

    var hold: String {
        switch self {
        case .low: Words.walkHoldLow
        case .eye: Words.walkHoldEye
        case .high: Words.walkHoldHigh
        }
    }

    var title: String {
        switch self {
        case .low: Words.walkMissingLow
        case .eye: Words.walkMissingEye
        case .high: Words.walkMissingHigh
        }
    }
}

enum WalkWords {
    static func hint(_ hint: CarWalkShown.Hint) -> String {
        switch hint {
        case .slowDown: Words.walkSlowDown
        case .tiltDown: Words.walkTiltDown
        case .tiltUp: Words.walkTiltUp
        case .keepWalking: Words.walkKeepWalking
        case let .goLeft(side): Words.walkGapLeft(self.side(side))
        case let .goRight(side): Words.walkGapRight(self.side(side))
        }
    }

    static func missing(_ ring: CarWalkShown.Ring) -> String {
        ring.taken.isEmpty ? Words.walkMissingWholeLap : ring.missing.map(side).joined(separator: ", ")
    }

    static func trouble(_ trouble: String) -> String {
        guard let words = troubles[trouble] else {
            preconditionFailure("no words for the walk trouble \(trouble)")
        }
        return words
    }

    static let cameraRefused = "CameraRefused"

    private static func side(_ side: String) -> String {
        guard let words = sides[side] else {
            preconditionFailure("no words for the side \(side)")
        }
        return words
    }

    private static let sides = [
        "Front": Words.walkSideFront,
        "Driver": Words.walkSideDriver,
        "Back": Words.walkSideBack,
        "Passenger": Words.walkSidePassenger,
    ]

    private static let troubles = [
        "NoSensors": Words.walkNoSensors,
        cameraRefused: Words.walkCameraRefused,
        "CameraFailed": Words.walkCameraFailed,
        "NoRoom": Words.walkNoRoom,
        "NotDeleted": Words.walkNotDeleted,
    ]
}
