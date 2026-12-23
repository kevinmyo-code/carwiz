import AVFoundation
import ImageIO
import UniformTypeIdentifiers

final class WalkShot: NSObject, AVCapturePhotoCaptureDelegate {
    struct Frame {
        let width: Int
        let height: Int
        let focal: Double?
    }

    private let file: URL
    private let fieldOfView: Double
    private let onEnd: (Result<Frame, Error>) -> Void

    init(file: URL, fieldOfView: Double, onEnd: @escaping (Result<Frame, Error>) -> Void) {
        self.file = file
        self.fieldOfView = fieldOfView
        self.onEnd = onEnd
    }

    func photoOutput(_ output: AVCapturePhotoOutput, didFinishProcessingPhoto photo: AVCapturePhoto, error: Error?) {
        if let error {
            onEnd(.failure(error))
        } else {
            onEnd(Result { try write(photo) })
        }
    }

    private func write(_ photo: AVCapturePhoto) throws -> Frame {
        guard let jpeg = photo.fileDataRepresentation(), let source = CGImageSourceCreateWithData(jpeg as CFData, nil) else {
            throw WalkCameraFailure.noImage
        }
        let options = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: WalkShot.longEdge,
        ] as CFDictionary
        guard let image = CGImageSourceCreateThumbnailAtIndex(source, 0, options), let into = CGImageDestinationCreateWithURL(file as CFURL, UTType.jpeg.identifier as CFString, 1, nil) else {
            throw WalkCameraFailure.noImage
        }
        CGImageDestinationAddImage(into, image, [kCGImageDestinationLossyCompressionQuality: WalkShot.quality] as CFDictionary)
        guard CGImageDestinationFinalize(into) else {
            throw WalkCameraFailure.noImage
        }
        return Frame(width: image.width, height: image.height, focal: focal(longEdge: max(image.width, image.height)))
    }

    private func focal(longEdge: Int) -> Double? {
        guard fieldOfView > 0 else { return nil }
        return Double(longEdge) / 2 / tan(fieldOfView / 2 * .pi / 180)
    }

    private static let longEdge = 2048
    private static let quality = 0.9
}
