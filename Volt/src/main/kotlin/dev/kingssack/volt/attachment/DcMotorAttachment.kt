package dev.kingssack.volt.attachment

import com.qualcomm.robotcore.hardware.DcMotor
import com.qualcomm.robotcore.hardware.DcMotorSimple
import dev.kingssack.volt.core.ConflictPolicy
import dev.kingssack.volt.core.VoltAction
import dev.kingssack.volt.util.Power
import dev.kingssack.volt.util.Ticks
import dev.kingssack.volt.util.power
import dev.kingssack.volt.util.telemetry.ActionTracer
import dev.kingssack.volt.util.ticks
import kotlin.time.Duration
import org.firstinspires.ftc.robotcore.external.Telemetry

/**
 * [DcMotorAttachment] is an Attachment that controls a [motor].
 *
 * @param name the name of the attachment
 * @param motor the motor to control
 * @param idlePower the idle power of the motor
 * @param maxPosition the maximum position of the motor
 * @param minPosition the minimum position of the motor
 * @param defaultConflictPolicy the default [ConflictPolicy] to use for actions created by this
 *   attachment
 * @param tracer the action tracer to trace actions created by this attachment
 */
open class DcMotorAttachment(
    name: String,
    protected val motor: DcMotor,
    private val idlePower: Power,
    private val maxPosition: Ticks,
    private val minPosition: Ticks = 0.ticks,
    direction: DcMotorSimple.Direction = DcMotorSimple.Direction.FORWARD,
    defaultConflictPolicy: ConflictPolicy = INTERRUPT,
    tracer: ActionTracer = ActionTracer,
) : Attachment(name, defaultConflictPolicy, tracer) {
    /**
     * @param name the name of the attachment
     * @param motor the motor to control
     * @param idlePower the idle power of the motor
     * @param maxPosition the maximum position of the motor
     * @param minPosition the minimum position of the motor
     * @param defaultConflictPolicy the default [ConflictPolicy] to use for actions created by this
     *   attachment
     * @param tracer the action tracer to trace actions created by this attachment
     * @see DcMotorAttachment
     */
    @JvmOverloads
    constructor(
        name: String,
        motor: DcMotor,
        idlePower: Double,
        maxPosition: Int,
        minPosition: Int = 0,
        direction: DcMotorSimple.Direction = DcMotorSimple.Direction.FORWARD,
        defaultConflictPolicy: ConflictPolicy = INTERRUPT,
        tracer: ActionTracer = ActionTracer,
    ) : this(
        name,
        motor,
        idlePower.power,
        maxPosition.ticks,
        minPosition.ticks,
        direction,
        defaultConflictPolicy,
        tracer,
    )

    init {
        // Set motor direction
        motor.direction = direction

        // Set zero power behavior
        motor.zeroPowerBehavior = DcMotor.ZeroPowerBehavior.BRAKE

        // Set motor mode
        motor.mode = DcMotor.RunMode.STOP_AND_RESET_ENCODER
        motor.mode = DcMotor.RunMode.RUN_USING_ENCODER
    }

    /** The position the [motor] is currently trying to reach */
    var currentTarget: Int = 0
        set(value) {
            val temp = value.coerceAtLeast(minPosition.value)
            field = temp.coerceAtMost(maxPosition.value)
        }

    /**
     * Resets the motor's encoder.
     *
     * @return a [VoltAction] to reset the motor's encoder
     */
    fun reset(): VoltAction =
        action("Reset motor") {
            init {
                motor.mode = DcMotor.RunMode.STOP_AND_RESET_ENCODER
                motor.mode = DcMotor.RunMode.RUN_USING_ENCODER
            }
        }

    /**
     * Move to a [position] at a specified [power].
     *
     * @return a [VoltAction] to move the motor to [position]
     */
    @JvmOverloads
    fun goTo(power: Power, position: Ticks, timeout: Duration? = null): VoltAction {
        require(position.value in minPosition.value..maxPosition.value)

        return action("Go to ${position.value} at ${power.value}") {
            this.timeout = timeout

            init {
                // Update current goal
                currentTarget = position.value

                // Set target position
                motor.mode = DcMotor.RunMode.RUN_USING_ENCODER
                motor.targetPosition = currentTarget
                motor.mode = DcMotor.RunMode.RUN_TO_POSITION

                // Set power
                motor.power = power.value
            }

            until {
                // Track motor position and target position in telemetry
                put("DcMotor $name position", motor.currentPosition)
                put("DcMotor $name target", motor.targetPosition)

                // Run until the motor is no longer busy
                !motor.isBusy
            }

            cleanup {
                // Stop the motor
                motor.power = idlePower.value
            }
        }
    }

    /** @see goTo */
    fun goTo(power: Double, position: Int, timeout: Duration? = null) =
        goTo(power.power, position.ticks, timeout)

    context(telemetry: Telemetry)
    override fun update() {
        // If no actions are running, set the motor to the current goal position
        if (!active) {
            motor.targetPosition = currentTarget
            motor.mode = DcMotor.RunMode.RUN_TO_POSITION
            motor.power = idlePower.value
        }

        // Update telemetry
        super.update()
        telemetry.addData("Target", currentTarget)
        telemetry.addData("Position", motor.currentPosition)
        telemetry.addData("Busy", motor.isBusy)
    }

    @Deprecated(
        message = "Use active and ConflictPolicy to manage state instead",
        level = DeprecationLevel.WARNING,
    )
    override fun stop() {
        super.stop()
        motor.power = 0.0
    }
}
