import SwiftUI

struct SegmentBar: View {
    let count: Int
    let lit: Int
    var height: CGFloat = OttoSize.segment

    var body: some View {
        HStack(spacing: OttoSpace.tight) {
            ForEach(0..<count, id: \.self) { segment in
                Capsule()
                    .fill(segment < lit ? OttoColors.ink : OttoColors.segmentOff)
            }
        }
        .frame(height: height)
        .accessibilityHidden(true)
    }
}
