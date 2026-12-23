import AVFoundation
import Combine
import OttoShared

final class WalkPlace: ObservableObject {
    @Published fileprivate(set) var bearing: Double?

    init(bearing: Double? = nil) {
        self.bearing = bearing
    }
}

final class CarWalkModel: ObservableObject {
    @Published private(set) var shown = CarWalkShown()
    let place = WalkPlace()
    let camera = WalkCamera()

    private let walk: PhoneCarWalk
    private let motion = WalkMotion()
    private var watches: [CallWatch] = []

    init(phone: OttoPhone) {
        walk = phone.carWalk
        camera.onFailure = { [walk] in walk.cameraFailed() }
    }

    func show(_ car: String) {
        leave()
        watches = [
            walk.watch(car: car) { [weak self] in self?.take(CarWalkShown(view: $0)) },
            walk.watchBearing { [weak self] in self?.place.bearing = $0?.doubleValue },
        ]
    }

    func leave() {
        walk.stop()
        rest()
        watches.forEach { $0.stop() }
        watches = []
        shown = CarWalkShown()
    }

    func start() {
        guard motion.isOnThisPhone else {
            walk.noSensors()
            return
        }
        AVCaptureDevice.requestAccess(for: .video) { [weak self] allowed in
            DispatchQueue.main.async {
                if allowed {
                    self?.walk.start()
                } else {
                    self?.walk.cameraRefused()
                }
            }
        }
    }

    func standsInFront() {
        walk.standsInFront()
    }

    func startLap() {
        walk.startLap()
    }

    func finish() {
        walk.stop()
    }

    func startOver() {
        walk.startOver()
    }

    private func take(_ next: CarWalkShown) {
        shown = next
        if case .cameraOn = next.phase {
            run()
        } else {
            rest()
        }
    }

    private func run() {
        guard !motion.running else { return }
        camera.start()
        motion.start { [walk, camera] in walk.aimed(motion: $0, camera: camera) }
    }

    private func rest() {
        guard motion.running else { return }
        motion.stop()
        camera.stop()
    }
}
