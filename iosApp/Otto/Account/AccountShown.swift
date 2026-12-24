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
        case signedIn(name: String?, provider: SignInProvider, sync: SyncState)
    }

    var holder = Holder.signedOut
    var signingIn: SignInProvider?
    var deleting = DeleteAccount.closed

    func hidden(canSignIn: Bool) -> Bool {
        holder == .signedOut && !canSignIn
    }

    var synced: Bool {
        guard case let .signedIn(_, _, sync) = holder else { return false }
        return sync.sharesWithAccount
    }

    static func holder(_ state: AccountState, sync: SyncState) -> Holder {
        guard let signedIn = state as? AccountStateSignedIn else { return .signedOut }
        return .signedIn(name: signedIn.account.name, provider: signedIn.account.provider, sync: sync)
    }
}

struct AccountActions {
    let onSignIn: (SignInProvider) -> Void
    let onAddToAccount: () -> Void
    let onSignOut: () -> Void
    let onAskDelete: () -> Void
    let onDelete: () -> Void
    let onCloseDelete: () -> Void

    static let ignored = AccountActions(onSignIn: { _ in }, onAddToAccount: {}, onSignOut: {}, onAskDelete: {}, onDelete: {}, onCloseDelete: {})
}

struct AccountToast: Equatable {
    let key: Int64
    let text: String
    let shownFor: Double
}
