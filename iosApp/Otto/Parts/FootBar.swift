import SwiftUI

struct FootBar<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        VStack(spacing: 0) {
            Rectangle().fill(OttoColors.ruleStrong).frame(height: OttoStroke.rule)
            VStack(spacing: 0) {
                content
            }
            .padding(.horizontal, OttoSpace.gutter)
            .padding(.top, OttoSpace.row)
            .padding(.bottom, OttoSpace.gutter)
        }
    }
}
