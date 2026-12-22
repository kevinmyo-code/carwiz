package app.otto.voice

import app.otto.model.LeakingFluid

internal data class LeakingFluidWords(val spoken: String, val signs: String, val warning: String) {
    val argument: String get() = spoken.replace(' ', '_')
}

internal val LeakingFluid.words: LeakingFluidWords
    get() = when (this) {
        LeakingFluid.EngineOil -> LeakingFluidWords(
            "engine oil",
            "brown to black and slick",
            "Check the oil level, on the dipstick or the car's display, and top it up before driving. A leak onto the exhaust is a fire risk, so if there is smoke, stop and get the car towed.",
        )
        LeakingFluid.Coolant -> LeakingFluidWords(
            "coolant",
            "green, orange, pink, or blue, with a sweet smell",
            "Never open the coolant cap while the engine is hot. Check the level with the engine cold. If the temperature climbs, pull over and stop the engine. Coolant is poisonous, so keep pets and children away from it.",
        )
        LeakingFluid.TransmissionFluid -> LeakingFluidWords(
            "transmission fluid",
            "red to brown, from an automatic transmission",
            "Low transmission fluid can make the gears slip and damage the transmission, so get the level checked before a long drive.",
        )
        LeakingFluid.GearOil -> LeakingFluidWords(
            "gear oil",
            "thick, with a strong sulfur smell",
            "Low gear oil can damage the gears, so get the level checked before a long drive.",
        )
        LeakingFluid.PowerSteeringFluid -> LeakingFluidWords(
            "power steering fluid",
            "red or amber",
            "Low power steering fluid can make the steering heavy, so get the level checked before a long drive.",
        )
        LeakingFluid.BrakeFluid -> LeakingFluidWords(
            "brake fluid",
            "clear to amber and slick, near a wheel or on the pedal side",
            "Do not drive the car, because a brake fluid leak can make the brakes fail. Get it towed.",
        )
        LeakingFluid.Fuel -> LeakingFluidWords(
            "fuel",
            "smells of fuel and evaporates",
            "Do not start or drive the car. Keep flames and sparks away from it, and get it towed.",
        )
        LeakingFluid.Water -> LeakingFluidWords(
            "water",
            "clear, with no smell, under the passenger side after using the A/C, which is normal",
            "Clear water with no smell under the passenger side is normal after using the A/C.",
        )
    }
