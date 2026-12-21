import OttoShared

enum DeleteAccount: Equatable {
    case closed
    case asking(failed: Bool)
    case deleting
    case deleted
}

struct AccountShown: Equatable {
    enum Holder: Equatable {
        case signedOut
        case signedIn(name: String?, provider: SignInProvider)
    }

    var holder = Holder.signedOut
    var signingIn: SignInProvider?
    var deleting = DeleteAccount.closed

    static func holder(_ state: AccountState) -> Holder {
        guard let signedIn = state as? AccountStateSignedIn else { return .signedOut }
        return .signedIn(name: signedIn.account.name, provider: signedIn.account.provider)
    }
}

struct AccountActions {
    let onSignIn: (SignInProvider) -> Void
    let onSignOut: () -> Void
    let onAskDelete: () -> Void
    let onDelete: () -> Void
    let onCloseDelete: () -> Void

    static let ignored = AccountActions(onSignIn: { _ in }, onSignOut: {}, onAskDelete: {}, onDelete: {}, onCloseDelete: {})
}

struct AccountToast: Equatable {
    let key: Int64
    let text: String
    let shownFor: Double
}
