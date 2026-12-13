import Foundation
import OttoShared
import Security

final class KeychainTokenStore: NSObject, TokenStore {
    private let item: [String: Any] = [
        kSecClass as String: kSecClassGenericPassword,
        kSecAttrService as String: "app.otto.install",
        kSecAttrAccount as String: "token",
    ]

    func read() -> String? {
        var search = item
        search[kSecReturnData as String] = true
        search[kSecMatchLimit as String] = kSecMatchLimitOne
        var found: CFTypeRef?
        guard SecItemCopyMatching(search as CFDictionary, &found) == errSecSuccess, let data = found as? Data else { return nil }
        return String(data: data, encoding: .utf8)
    }

    func write(token: String) {
        clear()
        var saved = item
        saved[kSecValueData as String] = Data(token.utf8)
        saved[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        let status = SecItemAdd(saved as CFDictionary, nil)
        if status != errSecSuccess {
            NSLog("Otto/Install keychain write failed with status %d", status)
        }
    }

    func clear() {
        SecItemDelete(item as CFDictionary)
    }
}
