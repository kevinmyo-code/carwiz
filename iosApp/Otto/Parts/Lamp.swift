import SwiftUI

struct Lamp: View {
    var color: Color = OttoColors.ink

    var body: some View {
        Circle()
            .fill(color)
            .frame(width: OttoSize.lamp, height: OttoSize.lamp)
    }
}
