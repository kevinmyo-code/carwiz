import OttoShared

final class PhoneSignIn: NSObject, ProviderSignIn {
    private let apple = AppleSignIn()

    func signIn(provider: SignInProvider, nonce: String, onEnd: @escaping (ProviderToken) -> Void) {
        if provider == SignInProvider.apple {
            apple.start(nonce: nonce, onEnd: onEnd)
        } else {
            GoogleAccountSignIn.start(nonce: nonce, onEnd: onEnd)
        }
    }
}
