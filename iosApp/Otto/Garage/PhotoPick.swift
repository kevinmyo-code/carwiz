import PhotosUI
import SwiftUI
import UIKit

enum PhotoPick {
    case camera(UIImage?)
    case library(PhotosPickerItem)

    func jpeg() async throws -> Data {
        let image = try await picked()
        guard let jpeg = PhotoPick.upright(image).jpegData(compressionQuality: PhotoPick.quality) else {
            throw PhotoNotRead()
        }
        return jpeg
    }

    private func picked() async throws -> UIImage {
        switch self {
        case let .camera(image?):
            return image
        case .camera(nil):
            throw PhotoNotRead()
        case let .library(item):
            guard let data = try await item.loadTransferable(type: Data.self), let image = UIImage(data: data) else {
                throw PhotoNotRead()
            }
            return image
        }
    }

    private static func upright(_ image: UIImage) -> UIImage {
        let pixels = CGSize(width: image.size.width * image.scale, height: image.size.height * image.scale)
        let shrink = min(1, longEdge / max(pixels.width, pixels.height))
        let size = CGSize(width: (pixels.width * shrink).rounded(), height: (pixels.height * shrink).rounded())
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        return UIGraphicsImageRenderer(size: size, format: format).image { _ in
            image.draw(in: CGRect(origin: .zero, size: size))
        }
    }

    private static let longEdge = CGFloat(CarPhoto.fullEdge)
    private static let quality = 0.85
}

struct PhotoNotRead: Error {}
