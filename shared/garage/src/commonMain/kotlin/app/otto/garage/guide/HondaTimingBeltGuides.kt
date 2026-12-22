package app.otto.garage.guide

import app.otto.garage.playbook.civicCar
import app.otto.garage.playbook.delSol

private const val TURN_ONE_WAY = "Turn the engine counterclockwise only, and only by hand. Honda warns that turning it the other way can set the belt tension wrong."

private const val STOP_IF_A_MARK_IS_OFF =
    "If a mark is off, or the engine stops hard while you turn it by hand, stop. Take the belt off and set the marks again. Never start the engine like that."

private const val BELT_OFF_MOVE_NOTHING =
    "With the belt off, move the crank or a cam only the small step back to its mark. A longer turn can push a piston into an open valve and bend it."

private val TIMING_BELT_CAUTIONS = listOf(TURN_ONE_WAY, BELT_OFF_MOVE_NOTHING, STOP_IF_A_MARK_IS_OFF, JACK_STANDS_ONLY)

private val TIMING_BELT_TOOLS = listOf(
    "Socket set",
    "Torque wrench that reads to 145 foot pounds",
    "Crank pulley holder and a long breaker bar",
    "Floor jack, a block of wood, and jack stands",
    "Paint marker",
)

internal val HONDA_TIMING_BELT_GUIDES = listOf(
    RepairGuide(
        id = "honda-d-series-timing-belt",
        title = "Timing belt on a single cam D16 engine",
        cars = listOf(civicCar(1992..2000, 1.6), delSol(1993..1997, 1.6)),
        signs = "The belt is due by miles, or nobody knows when it was last done. Honda's interval is 90,000 miles on cars through 1996 and 105,000 " +
            "miles on 1997 and newer cars, or 60,000 miles in extreme heat or cold. A worn belt gives no code. This guide is for the single cam D16.",
        difficulty = Difficulty.Hard,
        time = "4 to 6 hours",
        tools = TIMING_BELT_TOOLS,
        parts = listOf("Timing belt", "Valve cover gasket for a 1992 to 1995 car", "Water pump and tensioner, if worn or old", "Cam and crank oil seals, if they leak"),
        steps = listOf(
            "Work on a cold engine with the negative battery cable off. Raise the front on jack stands and take off the wheel and splash shield at the belt end.",
            "Unbolt the power steering pump and move it aside with its hoses on. Take off the power steering, air conditioning, and alternator belts.",
            "Hold the engine up with the jack and the wood under the oil pan. If the car has cruise control, move its actuator out of the way. Then take off the engine mount bracket on the belt side and the upper timing cover. On a 1992 to 1995 car, the valve cover comes off too.",
            "Turn the engine counterclockwise until the UP mark on the cam pulley is at the top. On a 1996 to 2000 engine, its two small marks sit level with the top of the cylinder head. On a 1992 to 1995 VTEC engine, its mark meets the pointer on the back cover.",
            "Hold the crank pulley, loosen its bolt, and take the pulley off. Take off the lower cover and the dipstick tube. On a 1996 to 2000 car, also unbolt the crank sensor from the oil pump.",
            "Loosen the tensioner's adjusting bolt half a turn, push the tensioner away from the belt, tighten the bolt, and slide the belt off.",
            "Spin the water pump and look for leaks. Replace it, and any leaking cam or crank seal, while the belt is off.",
            "Check both marks again. The groove on the crank's belt pulley meets the pointer on the oil pump, and the cam pulley's UP mark is at the top.",
            "Fit the new belt tightly in this order. Crank first, then the tensioner, the water pump, and the cam.",
            "Loosen the adjusting bolt so the tensioner springs onto the belt, then tighten it. Refit the lower cover and the crank pulley.",
            "Oil the crank bolt's threads and the face under its head. On a 1996 to 2000 Civic, tighten it to 20 newton meters, then another 90 degrees. On an older Civic or any del Sol, tighten it to 134 foot pounds.",
            "Turn the engine five or six full turns counterclockwise to seat the belt, and stop with cylinder 1 at the top again.",
            "Loosen the adjusting bolt half a turn, turn the crank counterclockwise until the cam pulley has moved three teeth, and tighten the adjusting bolt to 33 foot pounds.",
            "Bring cylinder 1 to the top again. The cam marks must line up while the white mark on the crank pulley, not the red one, meets the pointer on the lower cover. If either is off, take the belt off and start again. Then check the crank bolt at 134 foot pounds.",
            "Refit the engine mount to its factory torque, then the covers, belts, pump, and wheel. Reconnect the battery and start the engine.",
        ),
        cautions = TIMING_BELT_CAUTIONS,
        source = "https://charm.li/Honda/2000/Civic%20EX%20Coupe%20L4-1590cc%201.6L%20SOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Timing%20Components/Timing%20Belt/Service%20and%20Repair/Removal%20and%20Installation/",
    ),
    RepairGuide(
        id = "honda-b-series-timing-belt",
        title = "Timing belt on a twin cam B16 or B18 engine",
        cars = listOf(civicCar(1992..2000, 1.6), delSol(1994..1997, 1.6), integraFour(1994..2001)),
        signs = "The belt is due by miles, or nobody knows when it was last done, which is common after an engine swap. Honda's interval is 90,000 miles " +
            "on cars through 1996 and 105,000 miles on 1997 and newer cars, or 60,000 miles in extreme heat or cold. Acura adds a limit of 6 years through 1996 and 7 years after that. " +
            "Use 90,000 miles and 6 years for a 1997 Type R too. A worn belt gives no code. This guide is for the twin cam B16 and B18. On a Type R, check each torque in its own manual.",
        difficulty = Difficulty.Hard,
        time = "5 to 7 hours",
        tools = TIMING_BELT_TOOLS + "Two 5 millimeter pin punches for an Integra without VTEC",
        parts = listOf("Timing belt", "Valve cover gasket set", "Water pump and tensioner, if worn or old", "Cam and crank oil seals, if they leak"),
        steps = listOf(
            "Work on a cold engine with the negative battery cable off. Raise the front on jack stands and take off the wheel and splash shield at the belt end.",
            "Unbolt the power steering pump and move it aside with its hoses on. Take off the power steering, air conditioning, and alternator belts.",
            "Hold the engine up with the jack and the wood under the oil pan. If the car has cruise control, move its actuator out of the way. Then take off the engine mount on the belt side and the valve cover.",
            "Turn the engine counterclockwise until the UP marks on both cam pulleys point up and the marks between the pulleys line up. The white mark on the crank pulley, not the red one, meets the pointer.",
            "Hold the crank pulley, loosen its bolt, and take the pulley off. Then take off the middle and lower timing covers.",
            "Loosen the tensioner's adjusting bolt half a turn, push the tensioner away from the belt, tighten the bolt, and slide the belt off.",
            "Spin the water pump and look for leaks. Replace it, and any leaking cam or crank seal, while the belt is off.",
            "Set the crank groove to the pointer on the oil pump and line up the marks on both cam pulleys. On an Integra without VTEC, slide a 5 millimeter pin punch into the hole at the belt end of each cam to hold it.",
            "Fit the new belt tightly. Start at the crank, then go to the tensioner and the water pump. On a 1999 or 2000 Civic Si, the intake cam pulley comes next and the exhaust one last. On a del Sol or an Integra, or an engine from one, do the exhaust one first and the intake one last.",
            "Loosen the adjusting bolt so the tensioner springs onto the belt, then tighten it. Take out any pins. Refit the lower and middle covers and the crank pulley.",
            "Oil the threads and flange of the crank bolt, but not its washer. Tighten it to 130 foot pounds. With a new bolt or crank, go to 145, loosen it, then tighten to 130.",
            "Turn the engine about five full turns counterclockwise to seat the belt, and stop with cylinder 1 at the top again.",
            "Loosen the adjusting bolt half a turn, turn the crank counterclockwise until the cam pulleys have moved three teeth, and tighten the adjusting bolt to 40 foot pounds.",
            "Bring cylinder 1 to the top again and check the cam marks and the white crank mark. If one is off, take the belt off and start again. Then check the crank bolt at 130 foot pounds.",
            "Refit the engine mount to its factory torque, then the covers, belts, pump, and wheel. Reconnect the battery and start the engine.",
        ),
        cautions = TIMING_BELT_CAUTIONS + "Take the pin punches out before you turn the engine. Turning it with them in breaks parts.",
        source = "https://charm.li/Honda/2000/Civic%20Si%202Dr%20Coupe%20L4-1595cc%201.6L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Timing%20Components/Timing%20Belt/Service%20and%20Repair/Removal%20and%20Installation/",
    ),
)
