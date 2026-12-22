enum PhotoText {
    case lines([String])
    case unreadable
}

protocol PhotoReader {
    func read(_ photo: PhotoPick) async -> PhotoText
}
