import OttoShared
import SwiftUI
import UIKit

struct PhotoThumb: View {
    let photo: Photo
    @State private var image: UIImage?
    @Environment(\.displayScale) private var displayScale

    init(photo: Photo) {
        self.photo = photo
        _image = State(initialValue: PhotoThumbs.cached(photo))
    }

    var body: some View {
        OttoColors.sunk
            .frame(width: OttoSize.photoWidth, height: OttoSize.photoHeight)
            .overlay {
                if let image {
                    Image(uiImage: image)
                        .resizable()
                        .scaledToFill()
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: OttoRadius.field))
            .accessibilityHidden(true)
            .task(id: photo) { image = await PhotoThumbs.of(photo, scale: displayScale) }
    }
}

private enum PhotoThumbs {
    private static let made = NSCache<Photo, UIImage>()

    static func cached(_ photo: Photo) -> UIImage? {
        made.object(forKey: photo)
    }

    static func of(_ photo: Photo, scale: CGFloat) async -> UIImage? {
        if let hit = cached(photo) { return hit }
        guard let full = UIImage(data: photo.data()), full.size.width > 0, full.size.height > 0 else { return nil }
        let fill = max(OttoSize.photoWidth / full.size.width, OttoSize.photoHeight / full.size.height) * scale
        let size = CGSize(width: (full.size.width * fill).rounded(.up), height: (full.size.height * fill).rounded(.up))
        guard let thumb = await full.byPreparingThumbnail(ofSize: size) else { return nil }
        made.setObject(thumb, forKey: photo)
        return thumb
    }
}
