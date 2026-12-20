import SwiftUI

struct CallTranscript: View {
    let lines: [CallShown.Line]

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: OttoSpace.gutter) {
                ForEach(lines) { line in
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
