import SwiftUI

struct CallTranscript: View {
    let lines: [CallShown.Line]
    @Environment(\.moves) private var moves

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                ForEach(lines) { line in
                    CallLine(line: line)
                        .padding(.top, line.id == 0 ? 0 : OttoSpace.gutter)
                        .transition(.callLine(moves: moves))
                }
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
