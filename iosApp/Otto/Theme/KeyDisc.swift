import SwiftUI

struct KeyDisc: View {
    let icon: OttoIcon
    let on: Bool
    var size: CGFloat = OttoSize.callKey
    var iconSize: CGFloat = OttoSize.callKeyIcon

    var body: some View {
        Punched(icon: icon, size: iconSize)
            .foregroundStyle(on ? OttoColors.call : OttoColors.onCall)
            .frame(width: size, height: size)
            .background(on ? OttoColors.onCall : OttoColors.callKey, in: Circle())
    }

    static let disabledOpacity = 0.5
}
