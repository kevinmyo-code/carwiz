import AVFoundation

enum CameraAccess {
    static func open(_ camera: @escaping () -> Void, refused: @escaping () -> Void) {
        AVCaptureDevice.requestAccess(for: .video) { allowed in
            DispatchQueue.main.async { allowed ? camera() : refused() }
        }
    }
}
