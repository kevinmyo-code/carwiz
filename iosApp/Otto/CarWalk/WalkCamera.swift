import AVFoundation
import OttoShared
import SwiftUI

final class WalkCamera: NSObject, WalkPhotographer {
    let session = AVCaptureSession()
    var onFailure: () -> Void = {}

    private let output = AVCapturePhotoOutput()
    private let queue = DispatchQueue(label: "otto.walk-camera")
    private var device: AVCaptureDevice?
    private var shots: [Int64: WalkShot] = [:]
    private var watches: [NSObjectProtocol] = []

    func start() {
        watchForFailure()
        queue.async { [self] in
            do {
                try setUp()
                session.startRunning()
            } catch {
                DispatchQueue.main.async { self.onFailure() }
            }
        }
    }

    func stop() {
        watches.forEach { NotificationCenter.default.removeObserver($0) }
        watches = []
        queue.async { [self] in
            session.stopRunning()
            freeColors()
        }
    }

    func take(into: String, onTaken: @escaping (KotlinInt, KotlinInt, KotlinDouble?) -> Void, onFailed: @escaping (String) -> Void) {
        queue.async { [self] in
            guard session.isRunning, let device else {
                DispatchQueue.main.async { onFailed("the camera is closed") }
                return
            }
            keepSettledColors(device)
            let settings = AVCapturePhotoSettings(format: [AVVideoCodecKey: AVVideoCodecType.jpeg])
            settings.flashMode = .off
            settings.photoQualityPrioritization = .speed
            let id = settings.uniqueID
            let shot = WalkShot(file: URL(fileURLWithPath: into), fieldOfView: Double(device.activeFormat.videoFieldOfView)) { [weak self] result in
                self?.queue.async { self?.shots[id] = nil }
                DispatchQueue.main.async {
                    switch result {
                    case let .success(frame):
                        onTaken(KotlinInt(int: Int32(frame.width)), KotlinInt(int: Int32(frame.height)), frame.focal.map(KotlinDouble.init(double:)))
                    case let .failure(error):
                        onFailed(error.localizedDescription)
                    }
                }
            }
            shots[id] = shot
            output.capturePhoto(with: settings, delegate: shot)
        }
    }

    private func setUp() throws {
        guard device == nil else { return }
        guard let camera = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: .back) else {
            throw WalkCameraFailure.noCamera
        }
        let input = try AVCaptureDeviceInput(device: camera)
        session.beginConfiguration()
        defer { session.commitConfiguration() }
        session.automaticallyConfiguresApplicationAudioSession = false
        session.sessionPreset = .photo
        guard session.canAddInput(input), session.canAddOutput(output) else {
            throw WalkCameraFailure.noCamera
        }
        session.addInput(input)
        session.addOutput(output)
        output.maxPhotoQualityPrioritization = .speed
        if let connection = output.connection(with: .video), connection.isVideoRotationAngleSupported(WalkCamera.upright) {
            connection.videoRotationAngle = WalkCamera.upright
        }
        device = camera
    }

    private func keepSettledColors(_ device: AVCaptureDevice) {
        guard device.whiteBalanceMode == .continuousAutoWhiteBalance, !device.isAdjustingWhiteBalance else { return }
        setWhiteBalance(.locked, on: device)
    }

    private func freeColors() {
        guard let device, device.whiteBalanceMode == .locked else { return }
        setWhiteBalance(.continuousAutoWhiteBalance, on: device)
    }

    private func setWhiteBalance(_ mode: AVCaptureDevice.WhiteBalanceMode, on device: AVCaptureDevice) {
        guard device.isWhiteBalanceModeSupported(mode), (try? device.lockForConfiguration()) != nil else { return }
        device.whiteBalanceMode = mode
        device.unlockForConfiguration()
    }

    private func watchForFailure() {
        watches = [AVCaptureSession.runtimeErrorNotification, AVCaptureSession.wasInterruptedNotification].map { name in
            NotificationCenter.default.addObserver(forName: name, object: session, queue: .main) { [weak self] _ in self?.onFailure() }
        }
    }

    static let upright: CGFloat = 90
}

enum WalkCameraFailure: Error {
    case noCamera
    case noImage
}

struct WalkCameraPicture: UIViewRepresentable {
    let session: AVCaptureSession

    func makeUIView(context: Context) -> PreviewView {
        let view = PreviewView()
        view.preview.session = session
        view.preview.videoGravity = .resizeAspect
        return view
    }

    func updateUIView(_ view: PreviewView, context: Context) {}

    final class PreviewView: UIView {
        override static var layerClass: AnyClass { AVCaptureVideoPreviewLayer.self }

        var preview: AVCaptureVideoPreviewLayer {
            guard let layer = layer as? AVCaptureVideoPreviewLayer else {
                preconditionFailure("the preview view has another layer")
            }
            return layer
        }
    }
}
