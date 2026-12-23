import CoreMotion
import OttoShared

final class WalkMotion {
    private let manager = CMMotionManager()

    var isOnThisPhone: Bool { manager.isDeviceMotionAvailable }

    var running: Bool { manager.isDeviceMotionActive }

    func start(onAim: @escaping (WalkMotionSample) -> Void) {
        manager.deviceMotionUpdateInterval = WalkMotion.interval
        manager.startDeviceMotionUpdates(using: .xArbitraryZVertical, to: .main) { motion, _ in
            if let motion {
                onAim(WalkMotionSample(motion))
            }
        }
    }

    func stop() {
        manager.stopDeviceMotionUpdates()
    }

    private static let interval = 1.0 / 30
}

private extension WalkMotionSample {
    convenience init(_ motion: CMDeviceMotion) {
        let turned = motion.attitude.rotationMatrix
        let spin = motion.rotationRate
        let radians = (spin.x * spin.x + spin.y * spin.y + spin.z * spin.z).squareRoot()
        self.init(lookEast: -turned.m31, lookNorth: -turned.m32, lookUp: -turned.m33, turnRate: radians * 180 / .pi, atSeconds: motion.timestamp)
    }
}
