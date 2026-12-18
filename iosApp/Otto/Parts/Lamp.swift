import SwiftUI

struct Lamp: View {
    var body: some View {
        Circle()
            .fill(OttoColors.ink)
            .frame(width: OttoSize.lamp, height: OttoSize.lamp)
    }
}
