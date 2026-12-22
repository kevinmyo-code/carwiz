import OttoShared

enum AccountWords {
    static func provider(_ provider: SignInProvider) -> String {
        provider == SignInProvider.apple ? Words.accountWithApple : Words.accountWithGoogle
    }

    static func sync(_ state: SyncState) -> String? {
        switch state {
        case SyncState.working: Words.syncWorking
        case SyncState.instep: Words.syncInStep
        case SyncState.waiting: Words.syncWaiting
        case SyncState.anotheraccount: Words.syncAnotherAccount
        case SyncState.full: Words.syncFull
        case SyncState.notsetup: Words.syncNotSetUp
        default: nil
        }
    }

    static func failure(_ end: SignInEnd, with provider: SignInProvider) -> String? {
        switch end {
        case SignInEnd.signedin, SignInEnd.cancelled: nil
        case SignInEnd.notsetup: provider == SignInProvider.apple ? Words.signInAppleNotSetUp : Words.signInNotSetUp
        case SignInEnd.toomanytries: Words.signInTooMany
        case SignInEnd.unreachable: Words.signInUnreachable
        default: Words.signInFailed
        }
    }
}
