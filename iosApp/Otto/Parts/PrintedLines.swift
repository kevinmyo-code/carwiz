import CoreGraphics

struct PrintedPiece {
    let text: String
    let place: CGRect

    var looksLikeACode: Bool {
        text.count <= PrintedPiece.mostCodeCharacters && text.allSatisfy { $0.isLetter || $0.isNumber } && text.contains { $0.isNumber }
    }

    func isRight(of code: PrintedPiece) -> Bool {
        place.minX >= code.place.maxX && place.midY >= code.place.minY && place.midY <= code.place.maxY
    }

    private static let mostCodeCharacters = 8
}

enum PrintedLines {
    static func joined(_ pieces: [PrintedPiece]) -> [String] {
        var names: [Int: Int] = [:]
        var taken: Set<Int> = []
        for at in pieces.indices where pieces[at].looksLikeACode {
            let right = pieces.indices.filter { !taken.contains($0) && !pieces[$0].looksLikeACode && pieces[$0].isRight(of: pieces[at]) }
            guard let name = right.min(by: { pieces[$0].place.minX < pieces[$1].place.minX }) else { continue }
            names[at] = name
            taken.insert(name)
        }
        return pieces.indices.filter { !taken.contains($0) }.map { at in
            guard let name = names[at] else { return pieces[at].text }
            return pieces[at].text + columnGap + pieces[name].text
        }
    }

    private static let columnGap = "  "
}
