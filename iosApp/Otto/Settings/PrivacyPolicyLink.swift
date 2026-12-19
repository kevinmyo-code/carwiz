import OttoShared
import SwiftUI

func openPrivacyPolicy(_ openURL: OpenURLAction) {
    guard let link = URL(string: PrivacyPolicy.shared.LINK) else { return }
    openURL(link)
}
