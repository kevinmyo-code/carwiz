import SwiftUI
import UIKit

struct CameraOnly<Content: View>: View {
    @Environment(\.fixedCamera) private var fixedCamera
    @ViewBuilder let content: Content

    var body: some View {
        if fixedCamera ?? UIImagePickerController.isSourceTypeAvailable(.camera) {
            content
        }
    }
}

private struct FixedCameraKey: EnvironmentKey {
    static let defaultValue: Bool? = nil
}

extension EnvironmentValues {
    var fixedCamera: Bool? {
        get { self[FixedCameraKey.self] }
        set { self[FixedCameraKey.self] = newValue }
    }
}
