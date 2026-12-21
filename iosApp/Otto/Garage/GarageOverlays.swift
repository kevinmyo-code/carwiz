import SwiftUI

struct GarageOverlays: View {
    @ObservedObject var garage: GarageModel
    let callLive: Bool
    let onJustCheck: () -> Void

    var body: some View {
        if let notice = garage.shown.notesNotCleared {
            Toast(text: Words.carNotesNotCleared, key: notice, shownFor: GarageOverlays.failureShownFor) {
                garage.notesNoticeGone(notice)
            }
        }
        if let notice = garage.shown.notSaved {
            Toast(text: Words.garageNotSaved, key: notice, shownFor: GarageOverlays.failureShownFor) {
                garage.notSavedGone(notice)
            }
        }
        if let added = garage.added {
            Toast(text: Words.carAdded, key: added, shownFor: garage.toastShownFor) {
                garage.addedShown(added)
            }
        }
        if let logbook = garage.logbookToast {
            Toast(text: logbook.text, key: logbook.key, shownFor: garage.toastShownFor) {
                garage.logbookToastShown(logbook.key)
            }
        }
        if let failed = garage.photoFailed {
            Toast(text: failed.text, key: failed.key, shownFor: garage.toastShownFor) {
                garage.photoFailureShown(failed.key)
            }
        }
        if !garage.shown.problems.isEmpty {
            GarageProblemsSheet(problems: garage.shown.problems, onDismiss: garage.dismissProblems)
        }
        if let offer = garage.shown.newCar {
            NewCarSheet(offer: offer, onClaim: garage.claim, onAdd: garage.addScanned, onJustCheck: callLive ? nil : onJustCheck, onDismiss: garage.dismissScan)
        }
    }

    static let failureShownFor = 4.0
}
