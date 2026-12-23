import SwiftUI

struct Car3dPage: View {
    let car: GarageShown.Car
    let onGo: (AppScreen) -> Void
    let onBack: () -> Void
    @EnvironmentObject private var cars3d: Cars3dModel

    var body: some View {
        Car3dScreen(
            car: car.name,
            shown: cars3d.car(car.id),
            history: { cars3d.history(car.id, spot: $0) },
            onPhotograph: { onGo(.carWalk(car.id)) },
            onBuild: { cars3d.build(car.id) },
            onBack: onBack
        )
    }
}

struct CarWalkPage: View {
    let car: GarageShown.Car
    let onGo: (AppScreen) -> Void
    let onBack: () -> Void
    @EnvironmentObject private var cars3d: Cars3dModel
    @EnvironmentObject private var walk: CarWalkModel

    var body: some View {
        CarWalkScreen(
            car: car.name,
            shown: walk.shown,
            badPhotos: badPhotos,
            place: walk.place,
            actions: CarWalkActions(
                onStart: walk.start,
                onInFront: walk.standsInFront,
                onStartLap: walk.startLap,
                onFinish: walk.finish,
                onBuild: {
                    cars3d.build(car.id)
                    onGo(.car3d(car.id))
                },
                onStartOver: walk.startOver,
                onAppSettings: AppSettings.open,
                onBack: onBack
            )
        ) {
            WalkCameraPicture(session: walk.camera.session)
        }
    }

    private var badPhotos: Car3dShown.Build? {
        guard let build = cars3d.car(car.id).build, case .stopped(_, triesAgain: false) = build else { return nil }
        return build
    }
}
