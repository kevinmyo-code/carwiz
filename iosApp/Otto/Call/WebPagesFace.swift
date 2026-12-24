import SwiftUI

struct WebPagesFace: View {
    let pages: [ShownPage]
    @Environment(\.openURL) private var openURL

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            ForEach(Array(pages.enumerated()), id: \.offset) { index, page in
                OpenPageRow(name: page.title, line: page.site, ruled: index > 0) {
                    guard let link = URL(string: page.url) else { return }
                    openURL(link)
                }
            }
        }
    }
}
