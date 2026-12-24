import Foundation
import GoogleSignIn
import OttoShared

enum GoogleAccountSignIn {
    static func start(nonce: String, onEnd: @escaping (ProviderToken) -> Void) {
        guard let id = clientId else {
            onEnd(ProviderTokenNotSetUp.shared)
            return
        }
        guard let presenter = KeyWindow.topController else {
            onEnd(ProviderTokenFailed.shared)
            return
        }
        let google = GIDSignIn.sharedInstance
        google.configuration = GIDConfiguration(clientID: id)
        google.signIn(withPresenting: presenter, hint: nil, additionalScopes: nil, nonce: nonce) { result, error in
            let issued = result.flatMap(GoogleAccountSignIn.issuedToken)
            google.signOut()
            if let issued {
                onEnd(issued)
            } else {
                NSLog("Otto/Account Google sign-in ended with %@", String(describing: error))
                onEnd(GoogleAccountSignIn.token(after: error))
            }
        }
    }

    static func handle(_ url: URL) {
        if clientId != nil {
            _ = GIDSignIn.sharedInstance.handle(url)
        }
    }

    static var isSetUp: Bool {
        clientId != nil
    }

    private static var clientId: String? {
        guard let id = Bundle.main.object(forInfoDictionaryKey: "OttoGoogleClientID") as? String, !id.isEmpty else { return nil }
        return id
    }

    private static func issuedToken(_ result: GIDSignInResult) -> ProviderToken? {
        guard let idToken = result.user.idToken?.tokenString else { return nil }
        return ProviderTokenIssued(idToken: idToken, givenName: result.user.profile?.givenName, authorizationCode: nil)
    }

    private static func token(after error: Error?) -> ProviderToken {
        if (error as? GIDSignInError)?.code == .canceled {
            return ProviderTokenCancelled.shared
        }
        return ProviderTokenFailed.shared
    }
}
