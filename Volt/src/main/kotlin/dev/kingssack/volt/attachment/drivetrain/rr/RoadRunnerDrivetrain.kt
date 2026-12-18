package dev.kingssack.volt.attachment.drivetrain.rr

import com.acmerobotics.roadrunner.AccelConstraint
import com.acmerobotics.roadrunner.Pose2d
import com.acmerobotics.roadrunner.PoseVelocity2d
import com.acmerobotics.roadrunner.Rotation2d
import com.acmerobotics.roadrunner.TrajectoryActionBuilder
import com.acmerobotics.roadrunner.TurnConstraints
import com.acmerobotics.roadrunner.Vector2d
import com.acmerobotics.roadrunner.VelConstraint
import com.acmerobotics.roadrunner.ftc.LazyHardwareMapImu
import com.acmerobotics.roadrunner.ftc.throwIfModulesAreOutdated
import com.qualcomm.hardware.lynx.LynxModule
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot
import com.qualcomm.robotcore.hardware.HardwareMap
import com.qualcomm.robotcore.hardware.VoltageSensor
import dev.kingssack.volt.attachment.drivetrain.Drivetrain
import dev.kingssack.volt.core.toVoltAction
import dev.kingssack.volt.integrations.rr.localizer.RoadRunnerLocalizer
import dev.kingssack.volt.util.Degrees
import dev.kingssack.volt.util.Radians
import dev.kingssack.volt.util.radians
import dev.kingssack.volt.util.toRadians
import java.util.*
import org.firstinspires.ftc.robotcore.external.Telemetry

/**
 * A RoadRunner [Drivetrain].
 *
 * @param hardwareMap the hardware map
 * @param orientation the control hub's orientation
 * @param T the type of kinematics to use
 * @property voltageSensor the voltage sensor
 * @property lazyImu the lazy IMU
 * @property localizer the localizer
 */
abstract class RoadRunnerDrivetrain<T : Any>(
    hardwareMap: HardwareMap,
    orientation: RevHubOrientationOnRobot,
) : Drivetrain() {
    protected abstract val kinematics: T

    protected abstract val defaultTurnConstraints: TurnConstraints
    protected abstract val defaultVelConstraint: VelConstraint
    protected abstract val defaultAccelConstraint: AccelConstraint

    val voltageSensor: VoltageSensor = hardwareMap.voltageSensor.iterator().next()

    val lazyImu = LazyHardwareMapImu(hardwareMap, "imu", orientation)

    abstract val localizer: RoadRunnerLocalizer

    private val poseHistory = LinkedList<Pose2d>()

    init {
        throwIfModulesAreOutdated(hardwareMap)

        for (module in hardwareMap.getAll(LynxModule::class.java)) {
            module.setBulkCachingMode(LynxModule.BulkCachingMode.AUTO)
        }
    }

    private fun updatePoseEstimate(): PoseVelocity2d {
        val vel = localizer.update()
        poseHistory.add(localizer.pose)

        while (poseHistory.size > 100) {
            poseHistory.removeFirst()
        }

        return vel
    }

    /**
     * Create a new trajectory action builder.
     *
     * @param beginPose the current pose of the robot
     * @return the action builder
     */
    abstract fun driveActionBuilder(beginPose: Pose2d): TrajectoryActionBuilder

    /**
     * Build a trajectory action.
     *
     * @param from the starting pose
     * @return the built action
     */
    fun trajectory(
        from: Pose2d = localizer.pose,
        name: String = "Trajectory from $from",
        block: TrajectoryActionBuilder.() -> TrajectoryActionBuilder,
    ) = driveActionBuilder(from).block().build().toVoltAction(name)

    /**
     * Strafe from [from] to [to].
     *
     * @return the action
     */
    fun strafeTo(from: Pose2d, to: Vector2d) = trajectory(from, "Strafe to $to") { strafeTo(to) }

    /**
     * Strafe from [from] to [to].
     *
     * @return the action
     */
    fun strafeToLinearHeading(from: Pose2d, to: Pose2d) =
        trajectory(from, "Strafe to $to") { strafeToLinearHeading(to.position, to.heading) }

    /**
     * Spline from [from] to [to] with [tangent].
     *
     * @return the action
     */
    fun splineTo(from: Pose2d, to: Vector2d, tangent: Rotation2d) =
        trajectory(from, "Spline to $to with tangent $tangent") {
            splineTo(to, tangent)
        }

    /**
     * Spline from [from] to [to] with [tangent].
     *
     * @return the action
     */
    fun splineToLinearHeading(from: Pose2d, to: Pose2d, tangent: Rotation2d) =
        trajectory(from, "Spline to $to with tangent $tangent") {
            splineToLinearHeading(to, tangent)
        }

    /**
     * Turn from [from] to [to].
     *
     * @return the action
     */
    fun turnTo(from: Pose2d, to: Radians) =
        trajectory(from, "Turn to ${to.value} radians") { turnTo(to.value) }

    /** @see turnTo */
    fun turnTo(from: Pose2d, radians: Double) = turnTo(from, radians.radians)

    /**
     * Turn from [from] to [to].
     *
     * @return the action
     */
    fun turnTo(from: Pose2d, to: Degrees) =
        trajectory(from, "Turn to ${to.value} degrees") { turnTo(to.toRadians().value) }

    /**
     * Turn a certain number of [radians].
     *
     * @param from the starting pose
     * @return the action
     */
    fun turn(from: Pose2d, radians: Radians) =
        trajectory(from, "Turn ${radians.value} radians") { turn(radians.value) }

    /** @see turn */
    fun turn(from: Pose2d, radians: Double) = turn(from, radians.radians)

    /**
     * Turn a certain number of [degrees].
     *
     * @param from the starting pose
     * @return the action
     */
    fun turn(from: Pose2d, degrees: Degrees) =
        trajectory(from, "Turn ${degrees.value} degrees") { turn(degrees.toRadians().value) }

    context(telemetry: Telemetry)
    override fun update() {
        updatePoseEstimate()

        super.update()
        with(telemetry) {
            addData("x", localizer.pose.position.x)
            addData("y", localizer.pose.position.y)
            addData("heading (deg)", Math.toDegrees(localizer.pose.heading.toDouble()))
        }
    }
}
