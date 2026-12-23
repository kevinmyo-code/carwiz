import SwiftUI
import UIKit

struct CarHands: UIViewRepresentable {
    let onTurn: (CGPoint) -> Void
    let onZoom: (CGFloat) -> Void
    let onTap: (CGPoint) -> Void

    func makeUIView(context: Context) -> UIView {
        let view = UIView()
        let hands = context.coordinator
        let pan = UIPanGestureRecognizer(target: hands, action: #selector(Hands.panned))
        pan.maximumNumberOfTouches = 1
        let pinch = UIPinchGestureRecognizer(target: hands, action: #selector(Hands.pinched))
        for gesture in [pan, pinch, UITapGestureRecognizer(target: hands, action: #selector(Hands.tapped))] {
            gesture.delegate = hands
            view.addGestureRecognizer(gesture)
        }
        return view
    }

    func updateUIView(_ view: UIView, context: Context) {
        context.coordinator.car = self
    }

    func makeCoordinator() -> Hands {
        Hands(car: self)
    }

    final class Hands: NSObject, UIGestureRecognizerDelegate {
        var car: CarHands

        init(car: CarHands) {
            self.car = car
        }

        @objc func panned(_ pan: UIPanGestureRecognizer) {
            car.onTurn(pan.translation(in: pan.view))
            pan.setTranslation(.zero, in: pan.view)
        }

        @objc func pinched(_ pinch: UIPinchGestureRecognizer) {
            car.onZoom(pinch.scale)
            pinch.scale = 1
        }

        @objc func tapped(_ tap: UITapGestureRecognizer) {
            car.onTap(tap.location(in: tap.view))
        }

        func gestureRecognizer(_ gesture: UIGestureRecognizer, shouldBeRequiredToFailBy other: UIGestureRecognizer) -> Bool {
            !(gesture is UITapGestureRecognizer) && other.view is UIScrollView
        }
    }
}
