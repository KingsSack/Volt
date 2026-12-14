package dev.kingssack.volt.attachment

import com.qualcomm.robotcore.hardware.AnalogInput
import com.qualcomm.robotcore.hardware.CRServo
import com.qualcomm.robotcore.hardware.DcMotorSimple
import dev.kingssack.volt.core.ConflictPolicy
import dev.kingssack.volt.core.VoltAction
import dev.kingssack.volt.util.Power
import dev.kingssack.volt.util.Voltage
import dev.kingssack.volt.util.power
import dev.kingssack.volt.util.telemetry.ActionTracer
import org.firstinspires.ftc.robotcore.external.Telemetry

/**
 * [PotentiometerCRServoAttachment] is an [Attachment] that controls a [crServo] with a
 * [potentiometer].
 *
 * @param name the name of the cr servo
 * @param crServo the cr servo to control
 * @param potentiometer the potentiometer reading the position of the cr servo
 * @param direction the direction of the cr servo
 * @param defaultConflictPolicy the default [ConflictPolicy] to use for actions created by this
 *   attachment
 * @param tracer the action tracer to trace actions created by this attachment
 */
open class PotentiometerCRServoAttachment(
    name: String,
    crServo: CRServo,
    protected val potentiometer: AnalogInput,
    direction: DcMotorSimple.Direction,
    defaultConflictPolicy: ConflictPolicy = INTERRUPT,
    tracer: ActionTracer = ActionTracer,
) : CRServoAttachment(name, crServo, direction, defaultConflictPolicy, tracer) {
    /**
     * Move to a specified [target] at a specified [power].
     *
     * @return a [VoltAction] to move the cr servo to a certain position using a [potentiometer]
     */
    fun goTo(power: Power, target: Voltage): VoltAction {
        require(target.value in 0.0..potentiometer.maxVoltage) {
            "Voltage must be between 0 and ${potentiometer.maxVoltage}"
        }

        var reversing = false

        return action(name = "Go to voltage $target at power $power") {
            init {
                reversing = target.value < potentiometer.voltage
                crServo.power = if (reversing) -power.value else power.value
            }

            until {
                put("CRServo $name voltage", potentiometer.voltage)
                put("CRServo $name target voltage", target.value)
                put("CRServo $name power", crServo.power)
                (potentiometer.voltage > target.value) xor reversing
            }

            cleanup { setPower(0.0.power) }
        }
    }

    /** @see goTo */
    fun goTo(power: Double, target: Double) = goTo(Power(power), Voltage(target))

    context(telemetry: Telemetry)
    override fun update() {
        // Update telemetry
        super.update()
        telemetry.addData("Position", potentiometer.voltage)
    }
}
