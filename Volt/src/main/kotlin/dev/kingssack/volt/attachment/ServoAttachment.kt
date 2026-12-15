package dev.kingssack.volt.attachment

import com.qualcomm.robotcore.hardware.Servo
import dev.kingssack.volt.core.ConflictPolicy
import dev.kingssack.volt.core.VoltAction
import dev.kingssack.volt.util.ServoPosition
import dev.kingssack.volt.util.pos
import dev.kingssack.volt.util.telemetry.ActionTracer
import org.firstinspires.ftc.robotcore.external.Telemetry
import kotlin.math.abs

/**
 * [ServoAttachment] is an [Attachment] that controls a [servo].
 *
 * @param name the name of the servo
 * @param servo the servo to control
 * @param direction the direction of the servo
 * @param defaultConflictPolicy the default [ConflictPolicy] to use for actions created by this
 *   attachment
 * @param tracer the action tracer to trace actions created by this attachment
 * @property position the position of the servo
 */
open class ServoAttachment
@JvmOverloads
constructor(
    name: String,
    protected val servo: Servo,
    val direction: Servo.Direction = Servo.Direction.FORWARD,
    defaultConflictPolicy: ConflictPolicy = INTERRUPT,
    tracer: ActionTracer = ActionTracer,
) : Attachment(name, defaultConflictPolicy, tracer) {
    val position: ServoPosition
        get() = ServoPosition(servo.position)

    init {
        servo.direction = direction
    }

    /**
     * Go to a specified [target] position.
     *
     * @return an action to move the servo to a position
     */
    fun goTo(target: ServoPosition): VoltAction {
        val tolerance = 0.01

        return action(name = "Go to position $target") {
            init {
                servo.position = target.value
            }

            until { abs(position.value - target.value) < tolerance }
        }
    }

    /** @see goTo */
    fun goTo(target: Double) = goTo(target.pos)

    context(telemetry: Telemetry)
    override fun update() {
        // Update telemetry
        super.update()
        telemetry.addData("Position", servo.position)
    }
}
