import SwiftUI

struct RootView: View {
    let screenshot: String?
    @EnvironmentObject private var pastCalls: PastCallsModel
    @EnvironmentObject private var account: AccountModel
    @AppStorage(Appearance.storageKey) private var appearanceKey = Appearance.light.rawValue

    var body: some View {
        ZStack(alignment: .bottom) {
            if let fixed = screenshot.flatMap(FixedScreen.named) {
                fixed
            } else {
                RunningApp()
            }
            if screenshot == nil, let toast = pastCalls.shown.toast {
                Toast(text: toast.text, key: toast.id, shownFor: toast.shownFor, onGone: { pastCalls.toastGone(toast) })
            }
            if screenshot == nil, let toast = account.toast {
                Toast(text: toast.text, key: toast.key, shownFor: toast.shownFor, onGone: { account.toastGone(toast) })
            }
        }
        .modifier(MotionSwitch(fixed: screenshot != nil))
        .dynamicTypeSize(...TextSizeLimit.app)
        .preferredColorScheme(screenshot == nil ? appearance.scheme : nil)
    }

    private var appearance: Appearance {
        Appearance(rawValue: appearanceKey) ?? .light
    }
}
