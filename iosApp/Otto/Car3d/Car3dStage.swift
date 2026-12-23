import Combine
import SwiftUI
import WebKit

final class Car3dStage: ObservableObject {
    enum Phase: Equatable {
        case loading
        case ready
        case failed
    }

    @Published private(set) var phase = Phase.loading
    @Published private(set) var tapped: String?
    let picture: WKWebView
    private let guardian = StageGuard()

    init(file: String) {
        let setup = WKWebViewConfiguration()
        setup.setURLSchemeHandler(Car3dSite(file: file), forURLScheme: Car3dSite.scheme)
        setup.websiteDataStore = .nonPersistent()
        setup.userContentController.addUserScript(WKUserScript(source: Car3dStage.bridge, injectionTime: .atDocumentStart, forMainFrameOnly: true))
        setup.userContentController.add(guardian, name: Car3dStage.channel)
        picture = WKWebView(frame: .zero, configuration: setup)
        picture.isOpaque = false
        picture.backgroundColor = Car3dStage.light(OttoColors.page)
        picture.scrollView.isScrollEnabled = false
        picture.scrollView.contentInsetAdjustmentBehavior = .never
        picture.navigationDelegate = guardian
        guardian.onNews = { [weak self] in self?.hear($0) }
        picture.load(Car3dSite.start)
    }

    func sweep() {
        run("window.sweep('\(Car3dStage.hex(Car3dStage.light(OttoColors.scan)))')")
    }

    func paint(_ paint: CarPaint) {
        run("window.paint('\(paint.hex)')")
    }

    func turn(_ drag: CGPoint) {
        run("window.turn(\(Double(drag.x)),\(Double(drag.y)))")
    }

    func zoom(_ by: CGFloat) {
        run("window.zoom(\(Double(by)))")
    }

    func tap(_ at: CGPoint) {
        run("window.tap(\(Double(at.x)),\(Double(at.y)))")
    }

    func choose(_ spot: String) {
        run("window.choose('\(spot)')")
    }

    func leave() {
        tapped = nil
        run("window.leave()")
    }

    func markDue(_ spots: [String]) {
        let ids = spots.map { "'\($0)'" }.joined(separator: ",")
        run("window.markDue([\(ids)])")
    }

    private func run(_ script: String) {
        picture.evaluateJavaScript(script, completionHandler: nil)
    }

    private func hear(_ news: StageGuard.News) {
        switch news {
        case .ready:
            if phase == .loading {
                phase = .ready
            }
        case let .tapped(spot):
            tapped = spot
        case let .failed(why):
            NSLog("Otto/Garage 3D car not shown: %@", why)
            phase = .failed
        }
    }

    private static func light(_ color: Color) -> UIColor {
        UIColor(color).resolvedColor(with: UITraitCollection(userInterfaceStyle: .light))
    }

    private static func hex(_ color: UIColor) -> String {
        var (red, green, blue): (CGFloat, CGFloat, CGFloat) = (0, 0, 0)
        color.getRed(&red, green: &green, blue: &blue, alpha: nil)
        return "#" + [red, green, blue].map { String(format: "%02x", Int(($0 * 255).rounded())) }.joined()
    }

    private static let channel = "otto"
    private static let bridge = """
    (() => {
      const tell = (what, detail) => webkit.messageHandlers.\(channel).postMessage([what, detail]);
      window.OttoCar = { ready: () => tell('ready', ''), tapped: id => tell('tapped', id), failed: why => tell('failed', why) };
    })();
    """
}

private final class StageGuard: NSObject, WKScriptMessageHandler, WKNavigationDelegate {
    enum News {
        case ready
        case tapped(String)
        case failed(String)
    }

    var onNews: (News) -> Void = { _ in }

    func userContentController(_ controller: WKUserContentController, didReceive message: WKScriptMessage) {
        guard let words = message.body as? [String], words.count == 2 else { return }
        switch words[0] {
        case "ready": onNews(.ready)
        case "tapped": onNews(.tapped(words[1]))
        case "failed": onNews(.failed(words[1]))
        default: break
        }
    }

    func webView(_ webView: WKWebView, decidePolicyFor action: WKNavigationAction, decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
        decisionHandler(action.request.url?.scheme == Car3dSite.scheme ? .allow : .cancel)
    }

    func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation?, withError error: Error) {
        onNews(.failed(error.localizedDescription))
    }

    func webViewWebContentProcessDidTerminate(_ webView: WKWebView) {
        onNews(.failed("the page was closed by iOS"))
    }
}

struct Car3dPicture: UIViewRepresentable {
    let stage: Car3dStage

    func makeUIView(context: Context) -> WKWebView {
        stage.picture
    }

    func updateUIView(_ picture: WKWebView, context: Context) {}
}
