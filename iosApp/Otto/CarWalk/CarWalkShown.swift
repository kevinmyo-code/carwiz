import OttoShared

struct CarWalkShown: Equatable {
    enum Phase: Equatable {
        case loading
        case unreadable
        case resting(trouble: String?)
        case cameraOn(CameraOn)
    }

    enum CameraOn: Equatable {
        case inFront(lap: Ring.Name)
        case walking(lap: Ring.Name, hint: Hint)
        case lapDone(Ring.Name, next: Ring.Name)

        var lap: Ring.Name {
            switch self {
            case let .inFront(lap), let .walking(lap, _), let .lapDone(_, lap): lap
            }
        }
    }

    enum Hint: Equatable {
        case slowDown
        case tiltDown
        case tiltUp
        case keepWalking
        case goLeft(to: String)
        case goRight(to: String)
    }

    struct Ring: Equatable, Identifiable {
        enum Name: String, CaseIterable {
            case low = "Low"
            case eye = "Eye"
            case high = "High"
        }

        let name: Name
        let taken: Set<Int>
        let round: Bool
        let missing: [String]

        var id: Name { name }
    }

    var phase = Phase.loading
    var photos = 0
    var enoughPhotos = false
    var rings: [Ring] = []
    var slots = 0

    func taken(on lap: Ring.Name) -> Set<Int> {
        rings.first { $0.name == lap }?.taken ?? []
    }
}

extension CarWalkShown {
    init(view: CarWalkView) {
        self.init(
            phase: CarWalkShown.phase(view.phase),
            photos: Int(view.photos),
            enoughPhotos: view.enoughPhotos,
            rings: view.rings.map(Ring.init(view:)),
            slots: Int(view.slots)
        )
    }

    private static func phase(_ view: WalkPhaseView) -> Phase {
        if view is WalkLoadingView {
            return .loading
        }
        if view is WalkUnreadableView {
            return .unreadable
        }
        if let resting = view as? WalkRestingView {
            return .resting(trouble: resting.trouble)
        }
        if let inFront = view as? WalkInFrontView {
            return .cameraOn(.inFront(lap: Ring.name(inFront.ring)))
        }
        if let walking = view as? WalkWalkingView {
            return .cameraOn(.walking(lap: Ring.name(walking.ring), hint: hint(walking.hint)))
        }
        guard let done = view as? WalkLapDoneView else {
            preconditionFailure("no case for \(view)")
        }
        return .cameraOn(.lapDone(Ring.name(done.done), next: Ring.name(done.next)))
    }

    private static func hint(_ view: WalkHintView) -> Hint {
        if let gap = view.toward {
            return gap.way == "Left" ? .goLeft(to: gap.side) : .goRight(to: gap.side)
        }
        switch view.name {
        case "SlowDown": return .slowDown
        case "TiltDown": return .tiltDown
        case "TiltUp": return .tiltUp
        case "KeepWalking": return .keepWalking
        default: preconditionFailure("no case for the hint \(view.name)")
        }
    }
}

private extension CarWalkShown.Ring {
    init(view: WalkRingView) {
        self.init(name: CarWalkShown.Ring.name(view.ring), taken: Set(view.taken.map { Int($0.intValue) }), round: view.round, missing: view.missing)
    }

    static func name(_ ring: String) -> Name {
        guard let name = Name(rawValue: ring) else {
            preconditionFailure("no case for the lap \(ring)")
        }
        return name
    }
}
