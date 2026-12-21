package app.otto.voice

import app.otto.model.RepairKind
import app.otto.model.Symptom
import kotlin.test.Test
import kotlin.test.assertEquals

class RepairQuestionTest {
    @Test
    fun eachKindOfRepairIsAskedAboutInItsOwnWords() {
        val questions = """
            vacuum_leak: Did fixing the vacuum leak take care of it?
            air_intake: Did fixing the air intake take care of it?
            maf_sensor: Did the MAF sensor fix it?
            map_sensor: Did the MAP sensor fix it?
            intake_air_temp_sensor: Did the intake air temperature sensor fix it?
            fuel_pressure: Did fixing the fuel pressure take care of it?
            fuel_injector: Did the fuel injector fix it?
            fuel_pump_relay: Did the fuel pump relay fix it?
            exhaust_leak: Did fixing the exhaust leak take care of it?
            front_oxygen_sensor: Did the front oxygen sensor fix it?
            rear_oxygen_sensor: Did the rear oxygen sensor fix it?
            catalyst: Did the catalytic converter fix it?
            coolant_temp_sensor: Did the coolant temperature sensor fix it?
            thermostat: Did the thermostat fix it?
            cooling_system: Did fixing the cooling system take care of it?
            throttle_body: Did the throttle body fix it?
            idle_air_control: Did the idle air control valve fix it?
            throttle_position_sensor: Did the throttle position sensor fix it?
            spark_plugs: Did the spark plugs fix it?
            ignition_coil: Did the ignition coil fix it?
            engine_mechanical: Did the engine mechanical repair fix it?
            engine_oil: Did the engine oil fix it?
            valve_timing: Did fixing the valve timing take care of it?
            timing_chain: Did the timing chain fix it?
            crank_sensor: Did the crankshaft sensor fix it?
            cam_sensor: Did the camshaft sensor fix it?
            knock_sensor: Did the knock sensor fix it?
            egr_valve: Did the EGR valve fix it?
            egr_sensor: Did the EGR sensor fix it?
            purge_valve: Did the purge valve fix it?
            vent_valve: Did the vent valve fix it?
            evap_leak: Did fixing the EVAP leak take care of it?
            fuel_cap: Did the fuel cap fix it?
            tank_pressure_sensor: Did the tank pressure sensor fix it?
            wiring: Did fixing the wiring take care of it?
            computer: Did the engine computer fix it?
            brake_light_switch: Did the brake light switch fix it?
            transmission_fluid: Did the transmission fluid fix it?
            transmission_solenoid: Did the transmission solenoid fix it?
            valve_body: Did the valve body fix it?
            torque_converter: Did the torque converter fix it?
            transmission_speed_sensor: Did the transmission speed sensor fix it?
            transmission_internal: Did fixing the transmission internals take care of it?
            other: Did that repair fix it?
            valve_cover_gasket: Did the valve cover gasket fix it?
            oil_filter_housing_gasket: Did the oil filter housing gasket fix it?
            oil_pan_gasket: Did the oil pan gasket fix it?
            rear_main_seal: Did the rear main seal fix it?
            head_gasket: Did the head gasket fix it?
            coolant_hose: Did the coolant hose fix it?
            water_pump: Did the water pump fix it?
            radiator: Did the radiator fix it?
            cooling_fan: Did the cooling fan fix it?
            heater_core: Did the heater core fix it?
            fuel_line: Did the fuel line fix it?
            power_steering: Did fixing the power steering take care of it?
            wheel_bearing: Did the wheel bearing fix it?
            brake_pads_rotors: Did the brake pads and rotors fix it?
            brake_caliper: Did the brake caliper fix it?
            suspension: Did fixing the suspension take care of it?
            cv_axle: Did the CV axle fix it?
            tires: Did the tires fix it?
            wheel_balance: Did fixing the wheel balance take care of it?
            engine_mount: Did the engine mount fix it?
            drive_belt: Did the drive belt fix it?
            heat_shield: Did the heat shield fix it?
            clutch: Did the clutch fix it?
            cabin_filter: Did the cabin air filter fix it?
            battery: Did the battery fix it?
            alternator: Did the alternator fix it?
            starter: Did the starter fix it?
        """.trimIndent()
        assertEquals(questions.lines(), RepairKind.entries.map { "${it.wire}: ${RepairQuestion.about(RepairDone(it))}" })
    }

    @Test
    fun aProblemWithNoCodeIsNamedInTheQuestion() {
        val questions = listOf(
            "Did the oil pan gasket fix that leak?",
            "Did the oil pan gasket fix that smell?",
            "Did the oil pan gasket fix that noise?",
            "Did the oil pan gasket fix that vibration?",
            "Did the oil pan gasket fix the overheating?",
            "Did the oil pan gasket fix the trouble starting?",
            "Did the oil pan gasket fix it?",
        )
        assertEquals(questions, Symptom.entries.map { RepairQuestion.about(RepairDone(RepairKind.OilPanGasket, it)) })
    }
}
