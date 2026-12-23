import SwiftUI

enum Car3dShots {
    static func named(_ name: String) -> AnyView? {
        switch name {
        case "car3d-none": AnyView(car(Car3dShown()))
        case "car3d-sending": AnyView(car(Car3dShown(build: .sending(sent: 12, of: 84))))
        case "car3d-stopped": AnyView(car(Car3dShown(build: .stopped(reason: "BuilderBroke", triesAgain: true))))
        case "walk-intro": AnyView(walk(.resting(trouble: nil), photos: 0))
        case "walk-front": AnyView(walk(.cameraOn(.inFront(lap: .low)), photos: 0))
        case "walk-live": AnyView(walk(.cameraOn(.walking(lap: .low, hint: .keepWalking)), photos: 14))
        case "walk-report": AnyView(walk(.resting(trouble: nil), photos: 60))
        case "walk-badphotos": AnyView(walk(.resting(trouble: nil), photos: 108, badPhotos: .stopped(reason: "TooFewPhotosPlaced", triesAgain: false)))
        case "walk-build": AnyView(walk(.resting(trouble: nil), photos: 108, asking: .build))
        default: nil
        }
    }

    private static func car(_ shown: Car3dShown) -> some View {
        Car3dScreen(car: name, shown: shown, history: { _ in nil }, onPhotograph: {}, onBuild: {}, onBack: {})
    }

    private static func walk(_ phase: CarWalkShown.Phase, photos: Int, badPhotos: Car3dShown.Build? = nil, asking: CarWalkAsk? = nil) -> some View {
        CarWalkScreen(car: name, shown: shown(phase, photos: photos), badPhotos: badPhotos, place: WalkPlace(bearing: Double(photos) * slot), actions: .ignored, startsAsking: asking) {
            Punched(icon: .car, size: OttoSize.carOutline)
                .foregroundStyle(OttoColors.muted)
        }
    }

    private static func shown(_ phase: CarWalkShown.Phase, photos: Int) -> CarWalkShown {
        let rings = CarWalkShown.Ring.Name.allCases.enumerated().map { index, name in
            let taken = min(slots, max(0, photos - index * slots))
            return CarWalkShown.Ring(name: name, taken: Set(0..<taken), round: taken == slots, missing: taken == slots ? [] : ["Driver"])
        }
        return CarWalkShown(phase: phase, photos: photos, enoughPhotos: photos >= 20, rings: rings, slots: slots)
    }

    private static let name = "Daily driver"
    private static let slots = 36
    private static let slot = 10.0
}
