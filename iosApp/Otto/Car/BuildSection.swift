import SwiftUI

struct BuildSection: View {
    let build: CarBuild

    var body: some View {
        Block(head: Words.buildCard, spacing: 0) {
            ForEach(BuildWords.lines(build)) { line in
                FactRow(name: line.label, value: line.value)
            }
        }
    }
}
