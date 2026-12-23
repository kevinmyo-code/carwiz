import Foundation
import WebKit

final class Car3dSite: NSObject, WKURLSchemeHandler {
    private struct Page {
        let type: String
        let file: URL?
    }

    private let pages: [String: Page]

    init(file: String) {
        pages = [
            "/index.html": Page(type: "text/html", file: Car3dSite.asset("index.html")),
            "/stage.js": Page(type: "text/javascript", file: Car3dSite.asset("stage.js")),
            "/car-view.js": Page(type: "text/javascript", file: Car3dSite.asset("car-view.js")),
            "/three.js": Page(type: "text/javascript", file: Car3dSite.asset("three.js")),
            "/car.glb": Page(type: "model/gltf-binary", file: Car3dSite.asset(file, in: "car3d/cars")),
        ]
    }

    func webView(_ webView: WKWebView, start task: WKURLSchemeTask) {
        guard let url = task.request.url else {
            task.didFailWithError(URLError(.badURL))
            return
        }
        let page = pages[url.path]
        let body = page?.file.flatMap { try? Data(contentsOf: $0, options: .mappedIfSafe) }
        let headers = ["Content-Type": page?.type ?? "text/plain", "Content-Length": String(body?.count ?? 0), "Cache-Control": "no-store"]
        guard let answer = HTTPURLResponse(url: url, statusCode: body == nil ? 404 : 200, httpVersion: "HTTP/1.1", headerFields: headers) else {
            task.didFailWithError(URLError(.badServerResponse))
            return
        }
        task.didReceive(answer)
        task.didReceive(body ?? Data())
        task.didFinish()
    }

    func webView(_ webView: WKWebView, stop task: WKURLSchemeTask) {}

    static let scheme = "otto-car3d"
    static let start = URLRequest(url: URL(string: "\(scheme)://car/index.html")!)

    private static func asset(_ name: String, in folder: String = "car3d") -> URL? {
        Bundle.main.url(forResource: name, withExtension: nil, subdirectory: folder)
    }
}
