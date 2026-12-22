import Foundation
import OttoShared

final class CryptoKitCipher: NSObject, PhoneCipher {
    func seal(key: Data, plain: Data, context: Data) throws -> Data {
        try SealedBytes.seal(key: key, plain: plain, context: context)
    }

    func open(key: Data, sealed: Data, context: Data) -> Data? {
        SealedBytes.open(key: key, sealed: sealed, context: context)
    }

    func mac(key: Data, data: Data) -> Data {
        SealedBytes.mac(key: key, data: data)
    }
}
