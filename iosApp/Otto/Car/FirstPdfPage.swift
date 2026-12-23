import PDFKit
import SwiftUI

struct FirstPdfPage: View {
    let write: (URL) throws -> Void

    var body: some View {
        Image(uiImage: picture)
            .resizable()
            .scaledToFit()
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(OttoColors.sunk.ignoresSafeArea())
    }

    private var picture: UIImage {
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("pdf-shot.pdf")
        do {
            try write(url)
        } catch {
            preconditionFailure("the PDF was not written: \(error)")
        }
        guard let page = PDFDocument(url: url)?.page(at: 0) else {
            preconditionFailure("the PDF has no first page")
        }
        return page.thumbnail(of: CGSize(width: PdfPage.paper.width * 2, height: PdfPage.paper.height * 2), for: .mediaBox)
    }
}
