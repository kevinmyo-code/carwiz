import AuthenticationServices
import SwiftUI

struct AppleButton: View {
    let action: () -> Void
    @Environment(\.colorScheme) private var scheme

    var body: some View {
        AppleIdButton(style: scheme == .dark ? .white : .black, action: action)
            .id(scheme)
            .frame(maxWidth: .infinity)
            .frame(height: OttoSize.appleButton)
    }
}

private struct AppleIdButton: UIViewRepresentable {
    let style: ASAuthorizationAppleIDButton.Style
    let action: () -> Void

    func makeCoordinator() -> Tap {
        Tap(action: action)
    }

    func makeUIView(context: Context) -> ASAuthorizationAppleIDButton {
        let button = ASAuthorizationAppleIDButton(authorizationButtonType: .signIn, authorizationButtonStyle: style)
        button.cornerRadius = OttoSize.appleButton / 2
        button.addTarget(context.coordinator, action: #selector(Tap.tapped), for: .touchUpInside)
        return button
    }

    func updateUIView(_ button: ASAuthorizationAppleIDButton, context: Context) {
        context.coordinator.action = action
    }

    final class Tap: NSObject {
        var action: () -> Void

        init(action: @escaping () -> Void) {
            self.action = action
        }

        @objc func tapped() {
            action()
        }
    }
}
