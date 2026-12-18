import ImageIO
import UIKit

struct CarPhoto: Hashable {
    let path: String
    let edit: Int

    static let fullEdge = 1600
    static let thumbnailEdge = 168

    func image(longEdge: Int) async -> UIImage? {
        let path = path
        return await Task.detached(priority: .utility) { () -> UIImage? in
            guard let source = CGImageSourceCreateWithURL(URL(fileURLWithPath: path) as CFURL, nil) else { return nil }
            let options = [
                kCGImageSourceCreateThumbnailFromImageAlways: true,
                kCGImageSourceCreateThumbnailWithTransform: true,
                kCGImageSourceShouldCacheImmediately: true,
                kCGImageSourceThumbnailMaxPixelSize: longEdge,
            ] as CFDictionary
            return CGImageSourceCreateThumbnailAtIndex(source, 0, options).map { UIImage(cgImage: $0) }
        }.value
    }
}
