import SwiftUI
import UIKit

struct CarTurntable: View {
    let car: String
    let due: [String]
    let onOpen: () -> Void
    let onStop: () -> Void
    @StateObject private var stage: Car3dStage

    init(car: String, files: Car3dFiles, due: [String], onOpen: @escaping () -> Void, onStop: @escaping () -> Void) {
        self.car = car
        self.due = due
        self.onOpen = onOpen
        self.onStop = onStop
        _stage = StateObject(wrappedValue: Car3dStage(files: files))
    }

    var body: some View {
        let ready = stage.phase == .ready
        ZStack {
            Car3dPicture(stage: stage)
                .opacity(ready ? 1 : 0)
                .allowsHitTesting(false)
                .accessibilityHidden(true)
            if ready {
                TurnAndTap(onTurn: stage.turn, onTap: onOpen)
                    .accessibilityElement()
                    .accessibilityLabel(Words.car3dOf(car))
                    .accessibilityHint(Words.car3dOpen)
                    .accessibilityAddTraits(.isButton)
                    .accessibilityAction(.default, onOpen)
            }
        }
        .onChange(of: stage.phase) {
            switch stage.phase {
            case .loading:
                break
            case .ready:
                stage.rest()
                stage.markDue(due)
            case .failed:
                onStop()
            }
        }
        .onChange(of: due) {
            if stage.phase == .ready {
                stage.markDue(due)
            }
        }
    }
}

private struct TurnAndTap: UIViewRepresentable {
    let onTurn: (CGFloat) -> Void
    let onTap: () -> Void

    func makeUIView(context: Context) -> UIView {
        let view = UIView()
        let pan = UIPanGestureRecognizer(target: context.coordinator, action: #selector(Hand.panned))
        pan.delegate = context.coordinator
        view.addGestureRecognizer(pan)
        view.addGestureRecognizer(UITapGestureRecognizer(target: context.coordinator, action: #selector(Hand.tapped)))
        return view
    }

    func updateUIView(_ view: UIView, context: Context) {
        context.coordinator.turntable = self
    }

    func makeCoordinator() -> Hand {
        Hand(turntable: self)
    }

    final class Hand: NSObject, UIGestureRecognizerDelegate {
        var turntable: TurnAndTap

        init(turntable: TurnAndTap) {
            self.turntable = turntable
        }

        @objc func panned(_ pan: UIPanGestureRecognizer) {
            turntable.onTurn(pan.translation(in: pan.view).x)
            pan.setTranslation(.zero, in: pan.view)
        }

        @objc func tapped() {
            turntable.onTap()
        }

        func gestureRecognizerShouldBegin(_ recognizer: UIGestureRecognizer) -> Bool {
            guard let pan = recognizer as? UIPanGestureRecognizer else { return true }
            let speed = pan.velocity(in: pan.view)
            return abs(speed.x) > abs(speed.y)
        }
    }
}
