import SwiftUI

struct CarPartSheet: View {
    let spot: String
    let history: SpotHistory?
    let onDismiss: () -> Void

    var body: some View {
        Sheet(title: Car3dWords.spot(spot), onDismiss: onDismiss) {
            VStack(alignment: .leading, spacing: 0) {
                if let history {
                    rows(history)
                }
            }
        } buttons: {
            TonalButton(text: Words.close, action: onDismiss)
        }
    }

    @ViewBuilder private func rows(_ history: SpotHistory) -> some View {
        let known = history.due.count
        let listed = known + history.noRecord.count
        let done = history.done.prefix(CarPartSheet.newestEntries)
        ForEach(Array(history.due.enumerated()), id: \.element.id) { index, due in
            DueRow(due: due, ruled: index > 0)
        }
        ForEach(Array(history.noRecord.enumerated()), id: \.element) { index, item in
            DueRow(noRecord: item, ruled: known + index > 0)
        }
        ForEach(Array(done.enumerated()), id: \.element.id) { index, entry in
            LogRow(ruled: listed + index > 0) {
                LogLine(entry: entry)
            }
        }
        if listed + done.count == 0 {
            Muted(text: MaintenanceWords.noRecord)
        }
    }

    private static let newestEntries = 2
}
