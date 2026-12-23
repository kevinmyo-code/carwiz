import SwiftUI

enum Car3dShots {
    static func named(_ name: String) -> AnyView? {
        switch name {
        case "car3d": AnyView(home(picked: nil))
        case "car3d-paint": AnyView(home(picked: CarPaint.all.first { $0.id == "DeepRed" }, sheet: true))
        default: nil
        }
    }

    private static func home(picked: CarPaint?, sheet: Bool = false) -> some View {
        let shown = Car3dShown(file: "jeep-cherokee-xj.glb", paint: picked ?? CarPaint.all[0], paintPicked: picked != nil, photoInstead: false, due: ["front-left"])
        let in3d = CarIn3d(shown: shown, history: { _ in nil }, onPaint: { _ in }, onPhotoInstead: { _ in })
        return ZStack {
            VStack {
                CarStage(car: "Daily driver", photo: nil, actions: CarActions.ignored.photo, in3d: in3d, onPart: { _, _ in }, onPaint: {})
                Spacer(minLength: 0)
            }
            .padding(OttoSpace.edge)
            .background(OttoColors.page.ignoresSafeArea())
            if sheet {
                CarPaintSheet(picked: picked, onPick: { _ in }, onDismiss: {})
            }
        }
    }
}
