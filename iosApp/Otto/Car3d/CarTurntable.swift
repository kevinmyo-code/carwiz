import SwiftUI
import UIKit

struct CarTurntable: View {
    let car: String
    let paint: CarPaint
    let due: [String]
    let onPart: (_ spot: String, _ onClose: @escaping () -> Void) -> Void
    let onStop: () -> Void
    @StateObject private var stage: Car3dStage

    init(car: String, file: String, paint: CarPaint, due: [String], onPart: @escaping (_ spot: String, _ onClose: @escaping () -> Void) -> Void, onStop: @escaping () -> Void) {
        self.car = car
        self.paint = paint
        self.due = due
        self.onPart = onPart
        self.onStop = onStop
        _stage = StateObject(wrappedValue: Car3dStage(file: file))
    }

    var body: some View {
        let ready = stage.phase == .ready
        ZStack {
            Car3dPicture(stage: stage)
                .opacity(ready ? 1 : 0)
                .allowsHitTesting(false)
                .accessibilityHidden(true)
            if ready {
                CarHands(onTurn: stage.turn, onZoom: stage.zoom, onTap: stage.tap)
                    .accessibilityElement()
                    .accessibilityLabel(Words.car3dOf(car))
                    .accessibilityAddTraits(.isImage)
                    .accessibilityActions {
                        ForEach(Car3dWords.spots) { spot in
                            Button(spot.name) { stage.choose(spot.id) }
                        }
                    }
            }
        }
        .background(OttoColors.page)
        .environment(\.colorScheme, .light)
        .onChange(of: stage.tapped) {
            if let spot = stage.tapped {
                onPart(spot, stage.leave)
            }
        }
        .onChange(of: stage.phase) {
            switch stage.phase {
            case .loading:
                break
            case .ready:
                stage.paint(paint)
                stage.markDue(due)
            case .failed:
                onStop()
            }
        }
        .onChange(of: paint) {
            if stage.phase == .ready {
                stage.paint(paint)
            }
        }
        .onChange(of: due) {
            if stage.phase == .ready {
                stage.markDue(due)
            }
        }
    }
}
