import SwiftUI
import UIKit

struct SharedFile: Identifiable {
    let url: URL

    var id: URL { url }
}

struct SharedText: Identifiable {
    let text: String

    var id: String { text }
}

struct ShareSheet: UIViewControllerRepresentable {
    private let item: Any

    init(file: SharedFile) {
        item = file.url
    }

    init(text: SharedText) {
        item = text.text
    }

    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: [item], applicationActivities: nil)
    }

    func updateUIViewController(_ controller: UIActivityViewController, context: Context) {}
}
