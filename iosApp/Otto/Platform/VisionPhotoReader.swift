import ImageIO
import UIKit
import Vision

struct VisionPhotoReader: PhotoReader {
    func read(_ photo: PhotoPick) async -> PhotoText {
        await Task.detached(priority: .userInitiated) { () -> PhotoText in
            do {
                let image = try await photo.picked()
                return .lines(try VisionPhotoReader.lines(in: image))
            } catch {
                return .unreadable
            }
        }.value
    }

    private static func lines(in image: UIImage) throws -> [String] {
        guard let pixels = image.cgImage else { throw PhotoNotRead() }
        let barcodes = VNDetectBarcodesRequest()
        let text = VNRecognizeTextRequest()
        text.recognitionLevel = .accurate
        text.usesLanguageCorrection = false
        try VNImageRequestHandler(cgImage: pixels, orientation: orientation(image.imageOrientation), options: [:]).perform([barcodes, text])
        let payloads = (barcodes.results ?? []).compactMap { $0.payloadStringValue }
        let pieces = (text.results ?? []).compactMap { seen in
            seen.topCandidates(1).first.map { PrintedPiece(text: $0.string, place: seen.boundingBox) }
        }
        return payloads + PrintedLines.joined(pieces)
    }

    private static func orientation(_ shown: UIImage.Orientation) -> CGImagePropertyOrientation {
        switch shown {
        case .up: return .up
        case .down: return .down
        case .left: return .left
        case .right: return .right
        case .upMirrored: return .upMirrored
        case .downMirrored: return .downMirrored
        case .leftMirrored: return .leftMirrored
        case .rightMirrored: return .rightMirrored
        @unknown default: return .up
        }
    }
}
