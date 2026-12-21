package app.otto.voice

import app.otto.model.RepairKind
import app.otto.model.Symptom
import kotlin.test.Test
import kotlin.test.assertEquals

class RepairQuestionTest {
    @Test
    fun eachKindOfRepairIsAskedAboutInItsOwnWords() {
        val questions = """
            vacuum_leak: So, did fixing the vacuum leak take care of it?
            air_intake: So, did fixing the air intake take care of it?
            maf_sensor: So, did the MAF sensor fix it?
            map_sensor: So, did the MAP sensor fix it?
            intake_air_temp_sensor: So, did the intake air temperature sensor fix it?
            fuel_pressure: So, did fixing the fuel pressure take care of it?
            fuel_injector: So, did the fuel injector fix it?
            fuel_pump_relay: So, did the fuel pump relay fix it?
            exhaust_leak: So, did fixing the exhaust leak take care of it?
            front_oxygen_sensor: So, did the front oxygen sensor fix it?
            rear_oxygen_sensor: So, did the rear oxygen sensor fix it?
            catalyst: So, did the catalytic converter fix it?
            coolant_temp_sensor: So, did the coolant temperature sensor fix it?
            thermostat: So, did the thermostat fix it?
            cooling_system: So, did fixing the cooling system take care of it?
            throttle_body: So, did the throttle body fix it?
            idle_air_control: So, did the idle air control valve fix it?
            throttle_position_sensor: So, did the throttle position sensor fix it?
            spark_plugs: So, did the spark plugs fix it?
            ignition_coil: So, did the ignition coil fix it?
            engine_mechanical: So, did the engine mechanical repair fix it?
            engine_oil: So, did the engine oil fix it?
            valve_timing: So, did fixing the valve timing take care of it?
            timing_chain: So, did the timing chain fix it?
            crank_sensor: So, did the crankshaft sensor fix it?
            cam_sensor: So, did the camshaft sensor fix it?
            knock_sensor: So, did the knock sensor fix it?
            egr_valve: So, did the EGR valve fix it?
            egr_sensor: So, did the EGR sensor fix it?
            purge_valve: So, did the purge valve fix it?
            vent_valve: So, did the vent valve fix it?
            evap_leak: So, did fixing the EVAP leak take care of it?
            fuel_cap: So, did the fuel cap fix it?
            tank_pressure_sensor: So, did the tank pressure sensor fix it?
            wiring: So, did fixing the wiring take care of it?
            computer: So, did the engine computer fix it?
            brake_light_switch: So, did the brake light switch fix it?
            transmission_fluid: So, did the transmission fluid fix it?
            transmission_solenoid: So, did the transmission solenoid fix it?
            valve_body: So, did the valve body fix it?
            torque_converter: So, did the torque converter fix it?
            transmission_speed_sensor: So, did the transmission speed sensor fix it?
            transmission_internal: So, did fixing the transmission internals take care of it?
            other: So, did that repair fix it?
            valve_cover_gasket: So, did the valve cover gasket fix it?
            oil_filter_housing_gasket: So, did the oil filter housing gasket fix it?
            oil_pan_gasket: So, did the oil pan gasket fix it?
            rear_main_seal: So, did the rear main seal fix it?
            head_gasket: So, did the head gasket fix it?
            coolant_hose: So, did the coolant hose fix it?
            water_pump: So, did the water pump fix it?
            radiator: So, did the radiator fix it?
            cooling_fan: So, did the cooling fan fix it?
            heater_core: So, did the heater core fix it?
            fuel_line: So, did the fuel line fix it?
            power_steering: So, did fixing the power steering take care of it?
            wheel_bearing: So, did the wheel bearing fix it?
            brake_pads_rotors: So, did the brake pads and rotors fix it?
            brake_caliper: So, did the brake caliper fix it?
            suspension: So, did fixing the suspension take care of it?
            cv_axle: So, did the CV axle fix it?
            tires: So, did the tires fix it?
            wheel_balance: So, did fixing the wheel balance take care of it?
            engine_mount: So, did the engine mount fix it?
            drive_belt: So, did the drive belt fix it?
            heat_shield: So, did the heat shield fix it?
            clutch: So, did the clutch fix it?
            cabin_filter: So, did the cabin air filter fix it?
            battery: So, did the battery fix it?
            alternator: So, did the alternator fix it?
            starter: So, did the starter fix it?
        """.trimIndent()
        assertEquals(questions.lines(), RepairKind.entries.map { "${it.wire}: ${RepairQuestion.about(RepairDone(it))}" })
    }

    @Test
    fun aProblemWithNoCodeIsNamedInTheQuestion() {
        val questions = listOf(
            "So, did the oil pan gasket fix that leak?",
            "So, did the oil pan gasket fix that smell?",
            "So, did the oil pan gasket fix that noise?",
            "So, did the oil pan gasket fix that vibration?",
            "So, did the oil pan gasket fix the overheating?",
            "So, did the oil pan gasket fix the trouble starting?",
            "So, did the oil pan gasket fix it?",
        )
        assertEquals(questions, Symptom.entries.map { RepairQuestion.about(RepairDone(RepairKind.OilPanGasket, it)) })
    }
}
