package app.otto.obd

enum class MakerFamily(val said: String, private val makes: Set<String>) {
    Ford("Ford", setOf("FORD", "LINCOLN", "MERCURY")),
    Chrysler("Chrysler", setOf("CHRYSLER", "DODGE", "JEEP", "PLYMOUTH", "RAM")),
    Gm("GM", setOf("GM", "CHEVROLET", "BUICK", "CADILLAC", "GMC", "OLDSMOBILE", "PONTIAC", "SATURN", "HUMMER")),
    Geo("Geo", setOf("GEO")),
    Honda("Honda", setOf("HONDA", "ACURA")),
    Nissan("Nissan", setOf("NISSAN", "INFINITI", "DATSUN")),
    Toyota("Toyota", setOf("TOYOTA", "LEXUS", "SCION")),
    Volkswagen("Volkswagen", setOf("VOLKSWAGEN", "AUDI")),
    Bmw("BMW", setOf("BMW", "MINI")),
    Jaguar("Jaguar", setOf("JAGUAR")),
    Kia("Kia", setOf("KIA")),
    Mazda("Mazda", setOf("MAZDA")),
    Mercedes("Mercedes-Benz", setOf("MERCEDES-BENZ", "MERCEDES")),
    Mitsubishi("Mitsubishi", setOf("MITSUBISHI")),
    Subaru("Subaru", setOf("SUBARU")),
    Suzuki("Suzuki", setOf("SUZUKI"));

    companion object {
        fun of(make: String?): MakerFamily? {
            val name = make?.trim()?.uppercase() ?: return null
            return entries.firstOrNull { name in it.makes }
        }
    }
}
