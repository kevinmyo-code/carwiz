import OttoShared
import SwiftUI

struct AccountBlock: View {
    let shown: AccountShown
    let actions: AccountActions

    var body: some View {
        Block(head: Words.account, spacing: OttoSpace.apart) {
            switch shown.holder {
            case .signedOut:
                signedOut
            case let .signedIn(name, provider):
                signedIn(name: name, provider: provider)
            }
        }
    }

    private var signedOut: some View {
        Group {
            OttoText(Words.accountAbout, .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
            if shown.signingIn == SignInProvider.apple {
                TonalButton(text: Words.accountSigningIn, enabled: false, action: {})
            } else {
                AppleButton { actions.onSignIn(SignInProvider.apple) }
                    .allowsHitTesting(shown.signingIn == nil)
                    .opacity(shown.signingIn == nil ? 1 : 0.5)
            }
            TonalButton(
                text: shown.signingIn == SignInProvider.google ? Words.accountSigningIn : Words.accountGoogle,
                enabled: shown.signingIn == nil,
                mark: Image("ic_google_g"),
                action: { actions.onSignIn(SignInProvider.google) }
            )
        }
    }

    private func signedIn(name: String?, provider: SignInProvider) -> some View {
        Group {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(name ?? Words.accountSignedIn, .heading)
                OttoText(AccountWords.provider(provider), .small, color: OttoColors.muted)
            }
            .frame(maxWidth: .infinity, minHeight: OttoSize.listRow, alignment: .leading)
            TonalButton(text: Words.signOut, action: actions.onSignOut)
            OttoText(Words.deleteAccountAbout, .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
            TonalButton(text: Words.deleteAccount, action: actions.onAskDelete)
        }
    }
}
