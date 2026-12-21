import Foundation
import OttoShared
import Security

struct KeychainFailed: Error, CustomStringConvertible {
    let step: String
    let status: OSStatus

    var description: String { "keychain \(step) failed with status \(status)" }
}

final class KeychainTokenStore: NSObject, TokenStore {
    private let item: [String: Any] = [
        kSecClass as String: kSecClassGenericPassword,
        kSecAttrService as String: "app.otto.install",
        kSecAttrAccount as String: "token",
    ]

    func read_() throws -> String? {
        var search = item
        search[kSecReturnData as String] = true
        search[kSecMatchLimit as String] = kSecMatchLimitOne
        var found: CFTypeRef?
        let status = SecItemCopyMatching(search as CFDictionary, &found)
        if status == errSecItemNotFound {
            return nil
        }
        guard status == errSecSuccess else { throw KeychainFailed(step: "read", status: status) }
        guard let data = found as? Data, let token = String(data: data, encoding: .utf8) else { throw KeychainFailed(step: "read", status: errSecDecode) }
        return token
    }

    func write(token: String) throws {
        try clear_()
        var saved = item
        saved[kSecValueData as String] = Data(token.utf8)
        saved[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        let status = SecItemAdd(saved as CFDictionary, nil)
        guard status == errSecSuccess else { throw KeychainFailed(step: "write", status: status) }
    }

    func clear_() throws {
        let status = SecItemDelete(item as CFDictionary)
        guard status == errSecSuccess || status == errSecItemNotFound else { throw KeychainFailed(step: "clear", status: status) }
    }
}
