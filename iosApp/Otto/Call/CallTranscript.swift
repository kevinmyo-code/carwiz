import SwiftUI

struct CallTranscript: View {
    let lines: [CallShown.Line]
    let pages: [[ShownPage]]
    @Environment(\.moves) private var moves
    @State private var onScreen = false
    @State private var linesAbove: [Int] = []

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                ForEach(lines) { line in
                    pageCards(above: line.id)
                    CallLine(line: line)
                        .padding(.top, line.id == 0 ? 0 : OttoSpace.gutter)
                        .risesAsNewLine(when: moves && onScreen)
                }
                pageCards(above: lines.count)
            }
            .padding(.horizontal, OttoSpace.section)
            .padding(.vertical, OttoSpace.near)
        }
        .defaultScrollAnchor(.bottom)
        .mask {
            VStack(spacing: 0) {
                LinearGradient(colors: [.clear, .black], startPoint: .top, endPoint: .bottom).frame(height: CallTranscript.fade)
                Color.black
            }
        }
        .frame(maxHeight: .infinity)
        .onAppear { onScreen = true }
        .onChange(of: pages.count, initial: true) {
            linesAbove += Array(repeating: lines.count, count: max(0, pages.count - linesAbove.count))
        }
    }

    private func pageCards(above line: Int) -> some View {
        ForEach(pages.indices.filter { place(of: $0) == line }, id: \.self) { index in
            CallCardView(card: .webPages(pages[index]))
                .padding(.top, line == 0 ? 0 : OttoSpace.gutter)
                .risesAsNewLine(when: moves && onScreen)
        }
    }

    private func place(of index: Int) -> Int {
        index < linesAbove.count ? min(linesAbove[index], lines.count) : lines.count
    }

    private static let fade: CGFloat = 24
}

private struct CallLine: View {
    let line: CallShown.Line

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.tight) {
            OttoText(line.fromOtto ? Words.callTitle : Words.callYou, .label, color: OttoColors.onCall)
            if let photo = line.photo {
                PhotoThumb(photo: photo)
            }
            if line.fromOtto {
                OttoText(line.text, .speech, color: OttoColors.onCall)
            } else {
                OttoText(line.text, .lead, color: OttoColors.onCall)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
