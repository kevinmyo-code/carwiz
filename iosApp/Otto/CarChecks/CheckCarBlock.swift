import SwiftUI

struct CheckCarBlock: View {
    let onCheck: (AppScreen.Check) -> Void

    var body: some View {
        Block(head: Words.checkCar, spacing: 0) {
            OpenPageRow(name: Words.recalls, line: Words.recallsAbout, action: { onCheck(.recalls) })
            OpenPageRow(name: Words.ownTests, line: Words.ownTestsAbout, ruled: true, action: { onCheck(.ownTests) })
            OpenPageRow(name: Words.leakCheck, line: Words.leakCheckAbout, ruled: true, action: { onCheck(.leaks) })
        }
    }
}
