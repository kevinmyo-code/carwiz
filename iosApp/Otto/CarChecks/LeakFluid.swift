import OttoShared

struct LeakFluid: Identifiable {
    struct Place {
        let part: String
        let look: String
        let guide: String?
    }

    let id: String
    let name: String
    let signs: String
    let warning: String
    let places: [Place]
}

extension LeakFluid {
    init(view: LeakFluidView) {
        self.init(
            id: view.key,
            name: view.name,
            signs: view.signs,
            warning: view.warning,
            places: view.places.map { Place(part: $0.part, look: $0.look, guide: $0.guide) }
        )
    }
}
