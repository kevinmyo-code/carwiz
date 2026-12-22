import SwiftUI

enum CarEntryShots {
    static func named(_ name: String) -> AnyView? {
        switch name {
        case "vin-camera": AnyView(vinCamera)
        default: nil
        }
    }

    private static var vinCamera: some View {
        ZStack(alignment: .bottom) {
            OttoColors.page.ignoresSafeArea()
            VinSheet(current: nil, check: { _ in "Empty" }, onSave: { _ in }, onDismiss: {})
        }
        .environment(\.fixedCamera, true)
    }
}
