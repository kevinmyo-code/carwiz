import OttoShared

enum AccountShots {
    static let all: [String: AccountShown] = [
        "settings": AccountShown(),
        "settings-signed-in": AccountShown(holder: .signedIn(name: "Sam", provider: SignInProvider.apple, sync: SyncState.instep)),
        "settings-another-account": AccountShown(holder: .signedIn(name: "Sam", provider: SignInProvider.apple, sync: SyncState.anotheraccount)),
        "delete-account": AccountShown(holder: .signedIn(name: "Sam", provider: SignInProvider.google, sync: SyncState.instep), deleting: .asking(failed: false)),
    ]
}
