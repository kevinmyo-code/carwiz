import OttoShared

enum AccountShots {
    static let all: [String: AccountShown] = [
        "settings": AccountShown(),
        "settings-signed-in": AccountShown(holder: .signedIn(name: "Sam", provider: SignInProvider.apple)),
        "delete-account": AccountShown(holder: .signedIn(name: "Sam", provider: SignInProvider.google), deleting: .asking(failed: false)),
    ]
}
