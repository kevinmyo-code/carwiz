import ImageIO
import OttoShared
import PhotosUI
import SwiftUI
import UIKit

enum PhotoJpeg {
    static func of(picked: PhotosPickerItem) async throws -> Data {
        guard let data = try await picked.loadTransferable(type: Data.self) else { throw PhotoUnreadable() }
        return try await Task.detached(priority: .userInitiated) { try PhotoJpeg.shrunk(data) }.value
    }

    static func of(shot: UIImage?) async throws -> Data {
        guard let shot else { throw PhotoUnreadable() }
        return try await Task.detached(priority: .userInitiated) { try PhotoJpeg.redrawn(shot) }.value
    }

    private static func shrunk(_ picked: Data) throws -> Data {
        let options = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: longEdge,
        ] as CFDictionary
        guard let source = CGImageSourceCreateWithData(picked as CFData, [kCGImageSourceShouldCache: false] as CFDictionary),
              let upright = CGImageSourceCreateThumbnailAtIndex(source, 0, options)
        else { throw PhotoUnreadable() }
        return try jpeg(UIImage(cgImage: upright))
    }

    private static func redrawn(_ shot: UIImage) throws -> Data {
        let pixels = CGSize(width: shot.size.width * shot.scale, height: shot.size.height * shot.scale)
        guard pixels.width > 0, pixels.height > 0 else { throw PhotoUnreadable() }
        let fit = min(1, longEdge / max(pixels.width, pixels.height))
        let size = CGSize(width: (pixels.width * fit).rounded(), height: (pixels.height * fit).rounded())
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        let upright = UIGraphicsImageRenderer(size: size, format: format).image { _ in
            shot.draw(in: CGRect(origin: .zero, size: size))
        }
        return try jpeg(upright)
    }

    private static func jpeg(_ image: UIImage) throws -> Data {
        guard let data = image.jpegData(compressionQuality: quality) else { throw PhotoUnreadable() }
        return data
    }

    private static let longEdge = CGFloat(Photo.Companion.shared.LONG_EDGE_PX)
    private static let quality = CGFloat(Photo.Companion.shared.JPEG_QUALITY) / 100
}

struct PhotoUnreadable: Error {}
