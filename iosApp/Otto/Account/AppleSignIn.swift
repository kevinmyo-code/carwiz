import AuthenticationServices
import OttoShared

final class AppleSignIn: NSObject, ASAuthorizationControllerDelegate, ASAuthorizationControllerPresentationContextProviding {
    private struct Running {
        let controller: ASAuthorizationController
        let anchor: ASPresentationAnchor
        let onEnd: (ProviderToken) -> Void
    }

    private var running: Running?

    func start(nonce: String, onEnd: @escaping (ProviderToken) -> Void) {
        guard running == nil, let anchor = KeyWindow.window else {
            onEnd(ProviderTokenFailed.shared)
            return
        }
        let request = ASAuthorizationAppleIDProvider().createRequest()
        request.requestedScopes = [.fullName]
        request.nonce = nonce
        let controller = ASAuthorizationController(authorizationRequests: [request])
        controller.delegate = self
        controller.presentationContextProvider = self
        running = Running(controller: controller, anchor: anchor, onEnd: onEnd)
        controller.performRequests()
    }

    func presentationAnchor(for controller: ASAuthorizationController) -> ASPresentationAnchor {
        running?.anchor ?? ASPresentationAnchor()
    }

    func authorizationController(controller: ASAuthorizationController, didCompleteWithAuthorization authorization: ASAuthorization) {
        guard let credential = authorization.credential as? ASAuthorizationAppleIDCredential,
              let data = credential.identityToken,
              let idToken = String(data: data, encoding: .utf8)
        else {
            end(ProviderTokenFailed.shared)
            return
        }
        end(ProviderTokenIssued(idToken: idToken, givenName: credential.fullName?.givenName))
    }

    func authorizationController(controller: ASAuthorizationController, didCompleteWithError error: Error) {
        NSLog("Otto/Account Apple sign-in ended with %@", String(describing: error))
        end(AppleSignIn.token(after: error))
    }

    private func end(_ token: ProviderToken) {
        let onEnd = running?.onEnd
        running = nil
        onEnd?(token)
    }

    private static func token(after error: Error) -> ProviderToken {
        guard let code = (error as? ASAuthorizationError)?.code else { return ProviderTokenFailed.shared }
        switch code {
        case .canceled: return ProviderTokenCancelled.shared
        case .unknown: return ProviderTokenNotSetUp.shared
        default: return ProviderTokenFailed.shared
        }
    }
}
