import Foundation

struct SealedHistoryPdf {
    let checkPage: String
    let seal: (Data) async -> Data?

    func write(_ printed: PrintedHistory, to url: URL) async throws -> MadeFile {
        try pdf(printed, says: Words.shareSealed(checkPage)).write(to: url)
        if let sealed = await seal(try Data(contentsOf: url)) {
            try sealed.write(to: url)
            return MadeFile(url: url, unsealed: false)
        }
        try pdf(printed, says: Words.shareNotSealed).write(to: url)
        return MadeFile(url: url, unsealed: true)
    }

    private func pdf(_ printed: PrintedHistory, says seal: String) -> HistoryPdf {
        var printed = printed
        printed.seal = seal
        return HistoryPdf(printed: printed)
    }
}
