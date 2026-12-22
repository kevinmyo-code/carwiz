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
            case let .signedIn(name, provider, sync):
                signedIn(name: name, provider: provider, sync: sync)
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

    private func signedIn(name: String?, provider: SignInProvider, sync: SyncState) -> some View {
        Group {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(name ?? Words.accountSignedIn, .heading)
                OttoText(AccountWords.provider(provider), .small, color: OttoColors.muted)
            }
            .frame(maxWidth: .infinity, minHeight: OttoSize.listRow, alignment: .leading)
            if let line = AccountWords.sync(sync) {
                OttoText(line, .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
                    .onChange(of: line) { _, changed in AccessibilityNotification.Announcement(changed).post() }
            }
            if sync == SyncState.anotheraccount {
                TonalButton(text: Words.syncAddToAccount, action: actions.onAddToAccount)
            }
            TonalButton(text: Words.signOut, action: actions.onSignOut)
            OttoText(Words.deleteAccountAbout, .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
            TonalButton(text: Words.deleteAccount, action: actions.onAskDelete)
        }
    }
}
