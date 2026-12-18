import SwiftUI

struct Lamp: View {
    var color = OttoColors.ink

    var body: some View {
        Circle()
            .fill(color)
            .frame(width: OttoSize.lamp, height: OttoSize.lamp)
    }
}
