import Foundation

struct Vectors: Decodable {
    struct KnownMac: Decodable {
        let why: String
        let key: String
        let data: String
        let mac: String
    }

    struct Part: Decodable {
        let store: String
        let recordId: String
        let plain: String
        let sealed: Data

        var context: Data { Data("otto-sync/1/\(store)/\(recordId)".utf8) }
        var withoutVersion: Data { Data(sealed.dropFirst()) }
    }

    let sealKey: String
    let macs: [KnownMac]
    let parts: [Part]

    static func read(from path: String) throws -> Vectors {
        let decoder = JSONDecoder()
        decoder.keyDecodingStrategy = .convertFromSnakeCase
        decoder.dataDecodingStrategy = .base64
        return try decoder.decode(Vectors.self, from: Data(contentsOf: URL(fileURLWithPath: path)))
    }
}

struct CheckFailed: Error {
    let what: String
}

func require(_ holds: Bool, _ what: String) throws {
    guard holds else { throw CheckFailed(what: what) }
}

func bytes(hex: String) throws -> Data {
    let digits = Array(hex)
    try require(digits.count.isMultiple(of: 2), "\(hex) has an odd number of hex digits")
    return try Data(stride(from: 0, to: digits.count, by: 2).map { at in
        guard let byte = UInt8(String(digits[at...at + 1]), radix: 16) else { throw CheckFailed(what: "\(hex) is not hex") }
        return byte
    })
}

func changed(_ whole: Data, at place: Int) -> Data {
    var copy = whole
    copy[copy.startIndex + place] ^= 1
    return copy
}

func checkMacs(_ macs: [Vectors.KnownMac]) throws {
    try require(!macs.isEmpty, "vectors.json holds no macs")
    for known in macs {
        let made = try SealedBytes.mac(key: bytes(hex: known.key), data: bytes(hex: known.data))
        try require(made == bytes(hex: known.mac), "the mac is wrong for \(known.why)")
    }
}

func checkVectorsOpen(_ parts: [Vectors.Part], key: Data) throws {
    try require(!parts.isEmpty, "vectors.json holds no sealed parts")
    for part in parts {
        let opened = SealedBytes.open(key: key, sealed: part.withoutVersion, context: part.context)
        try require(opened == Data(part.plain.utf8), "the sealed vector \(part.recordId) does not open to its plaintext")
    }
}

func checkOthersStayShut(_ parts: [Vectors.Part], key: Data) throws {
    for part in parts {
        let sealed = part.withoutVersion
        for place in 0..<sealed.count {
            let opened = SealedBytes.open(key: key, sealed: changed(sealed, at: place), context: part.context)
            try require(opened == nil, "the vector \(part.recordId) still opens with byte \(place) changed")
        }
        for size in 0...28 {
            let opened = SealedBytes.open(key: key, sealed: Data(sealed.prefix(size)), context: part.context)
            try require(opened == nil, "the first \(size) bytes of the vector \(part.recordId) open")
        }
        let moved = SealedBytes.open(key: key, sealed: sealed, context: changed(part.context, at: 0))
        try require(moved == nil, "the vector \(part.recordId) opens under another context")
        let otherKey = SealedBytes.open(key: changed(key, at: 0), sealed: sealed, context: part.context)
        try require(otherKey == nil, "the vector \(part.recordId) opens under another key")
    }
}

func checkSealsOpen(_ parts: [Vectors.Part], key: Data) throws {
    for part in parts {
        let plain = Data(part.plain.utf8)
        let sealed = try SealedBytes.seal(key: key, plain: plain, context: part.context)
        try require(sealed.count == 12 + plain.count + 16, "a seal of \(plain.count) bytes has \(sealed.count) bytes, not a nonce, the text, and a tag")
        let opened = SealedBytes.open(key: key, sealed: sealed, context: part.context)
        try require(opened == plain, "a text sealed here does not open again")
    }
}

func checkNoncesDiffer(key: Data) throws {
    let nonces = try (0..<1_000).map { _ in try SealedBytes.seal(key: key, plain: Data(), context: Data()).prefix(12) }
    try require(Set(nonces).count == nonces.count, "two seals have the same nonce")
}

func checkSealedBytes(against path: String) throws {
    let vectors = try Vectors.read(from: path)
    let key = try bytes(hex: vectors.sealKey)
    try checkMacs(vectors.macs)
    try checkVectorsOpen(vectors.parts, key: key)
    try checkOthersStayShut(vectors.parts, key: key)
    try checkSealsOpen(vectors.parts, key: key)
    try checkNoncesDiffer(key: key)
}

func fail(_ message: String) -> Never {
    FileHandle.standardError.write(Data("\(message)\n".utf8))
    exit(1)
}

guard CommandLine.arguments.count == 2 else { fail("usage: cryptokit_check <path of vectors.json>") }

do {
    try checkSealedBytes(against: CommandLine.arguments[1])
    print("SealedBytes matches vectors.json")
} catch let failed as CheckFailed {
    fail("SealedBytes is wrong: \(failed.what)")
} catch {
    fail("the check could not run: \(error)")
}
