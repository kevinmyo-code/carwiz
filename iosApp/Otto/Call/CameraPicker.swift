import SwiftUI
import UIKit

struct CameraPicker: UIViewControllerRepresentable {
    let onShot: (UIImage?) -> Void
    let onClose: () -> Void

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.sourceType = .camera
        picker.delegate = context.coordinator
        return picker
    }

    func updateUIViewController(_ picker: UIImagePickerController, context: Context) {
        context.coordinator.camera = self
    }

    func makeCoordinator() -> Coordinator {
        Coordinator(camera: self)
    }

    final class Coordinator: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        var camera: CameraPicker

        init(camera: CameraPicker) {
            self.camera = camera
        }

        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
            camera.onShot(info[.originalImage] as? UIImage)
            camera.onClose()
        }

        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
            camera.onClose()
        }
    }
}
