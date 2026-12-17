package dev.kingssack.volt.attachment

import com.qualcomm.robotcore.hardware.CRServo
import com.qualcomm.robotcore.hardware.DcMotorSimple
import com.qualcomm.robotcore.util.ElapsedTime
import dev.kingssack.volt.core.ConflictPolicy
import dev.kingssack.volt.core.VoltAction
import dev.kingssack.volt.util.Power
import dev.kingssack.volt.util.power
import dev.kingssack.volt.util.telemetry.ActionTracer
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import org.firstinspires.ftc.robotcore.external.Telemetry

/**
 * [CRServoAttachment] is an [Attachment] that controls a [crServo].
 *
 * @param name the name of the attachment
 * @param crServo the cr servo to control
 * @param direction the direction of the cr servo
 * @param defaultConflictPolicy the default [ConflictPolicy] to use for actions created by this
 *   attachment
 * @param tracer the action tracer to trace actions created by this attachment
 */
open class CRServoAttachment
@JvmOverloads
constructor(
    name: String,
    protected val crServo: CRServo,
    direction: DcMotorSimple.Direction = DcMotorSimple.Direction.FORWARD,
    defaultConflictPolicy: ConflictPolicy = INTERRUPT,
    tracer: ActionTracer = ActionTracer,
) : Attachment(name, defaultConflictPolicy, tracer) {
    init {
        crServo.direction = direction
    }

    /**
     * Run for a specified [duration] and a specified [power].
     *
     * @return a [VoltAction] to run the cr servo for [duration] at [power]
     */
    fun runFor(power: Power, duration: Duration): VoltAction {
        val runtime = ElapsedTime()

        return action("Run for $duration at power ${power.value}") {
            init {
                runtime.reset()
                setPower(power)
            }

            until { runtime.seconds() >= duration.toDouble(SECONDS) }

            cleanup { setPower(0.0.power) }
        }
    }

    /** @see runFor */
    fun runFor(power: Double, seconds: Double) = runFor(power.power, seconds.seconds)

    /**
     * Run for a specified [duration] and a specified [power].
     *
     * @return a [VoltAction] to run the cr servo for [duration] at [power]
     */
    @Deprecated(
        message = "Use runFor() instead",
        replaceWith = ReplaceWith("runFor(power, duration)"),
        level = DeprecationLevel.WARNING,
    )
    fun moveFor(power: Power, duration: Duration): VoltAction = runFor(power, duration)

    /** @see moveFor */
    @Deprecated(
        message = "Use runFor() instead",
        replaceWith = ReplaceWith("runFor(power, seconds)"),
        level = DeprecationLevel.WARNING,
    )
    fun moveFor(power: Double, seconds: Double) = runFor(power, seconds)

    /**
     * Run the cr servo at a specified [power].
     *
     * @return a [VoltAction] to run the cr servo at [power]
     */
    fun runAt(power: Power): VoltAction =
        action("Run at power ${power.value}") {
            init { setPower(power) }
        }

    /** @see runAt */
    fun runAt(power: Double) = runAt(power.power)

    /**
     * Run the cr servo at a specified [power].
     *
     * @return a [VoltAction] to run the cr servo at [power]
     */
    @Deprecated(
        message = "Use runAt() instead",
        replaceWith = ReplaceWith("runAt(power)"),
        level = DeprecationLevel.WARNING,
    )
    fun start(power: Power): VoltAction = runAt(power)

    /** @see start */
    @Deprecated(
        message = "Use runAt() instead",
        replaceWith = ReplaceWith("runAt(power)"),
        level = DeprecationLevel.WARNING,
    )
    fun start(power: Double) = runAt(power)

    protected fun setPower(power: Power) {
        crServo.power = power.value
    }

    context(telemetry: Telemetry)
    override fun update() {
        // Update telemetry
        super.update()
        telemetry.addData("Power", crServo.power)
    }

    @Deprecated(
        message = "Use active and ConflictPolicy to manage state instead",
        level = DeprecationLevel.WARNING,
    )
    override fun stop() {
        super.stop()
        setPower(0.0.power)
    }
}
