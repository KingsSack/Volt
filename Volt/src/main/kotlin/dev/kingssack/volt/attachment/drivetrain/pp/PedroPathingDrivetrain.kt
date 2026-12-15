package dev.kingssack.volt.attachment.drivetrain.pp

import com.acmerobotics.roadrunner.PoseVelocity2d
import com.pedropathing.api.PoseFactory
import com.pedropathing.follower.Follower
import com.pedropathing.math.Pose
import com.pedropathing.paths.Path
import dev.kingssack.volt.attachment.drivetrain.Drivetrain
import dev.kingssack.volt.core.VoltAction
import dev.kingssack.volt.util.Radians
import dev.kingssack.volt.util.toDegrees
import org.firstinspires.ftc.robotcore.external.Telemetry

/**
 * A PedroPathing [Drivetrain].
 *
 * A pre-built [Drivetrain] that integrates with the PedroPathing library.
 *
 * @param follower the path follower instance
 * @param poseFactory the pose factory to use
 * @param initialPose the robot's initial pose
 * @property pose the robot's current pose
 */
abstract class PedroPathingDrivetrain(
    protected val follower: Follower,
    val poseFactory: PoseFactory = PoseFactory.radians(),
    initialPose: Pose = poseFactory.of(0.0, 0.0, 0.0),
) : Drivetrain() {
    val pose: Pose
        get() = follower.pose()

    init {
        follower.setPose(initialPose)
        follower.update()
    }

    override fun setDrivePowers(powers: PoseVelocity2d) {
        follower.manual(powers.linearVel.x, powers.linearVel.y, powers.angVel)
    }

    /**
     * Follows the given path using PedroPathing.
     *
     * @param path to follow
     * @return the action that follows the provided [path]
     */
    fun followPath(path: Path): VoltAction =
        action(name = "Follow path to (${path.endPose().x()}, ${path.endPose().y()})") {
            init { follower.follow(path) }

            until { follower.atParametricEnd() }
        }

    /**
     * Holds the specified [hold] pose using PedroPathing. Completes instantly.
     *
     * @param hold the pose to hold, defaults to the current pose
     * @return the action that holds the specified [hold] pose
     */
    @JvmOverloads
    fun hold(hold: Pose = pose): VoltAction =
        action(name = "Hold (${pose.x()}, ${pose.y()})") {
            init { follower.hold(hold) }
        }

    context(telemetry: Telemetry)
    override fun update() {
        follower.update()
        super.update()
        with(telemetry) {
            addData("x (in)", "%.2f".format(pose.x()))
            addData("y (in)", "%.2f".format(pose.y()))
            addData("heading (deg)", "%.1f".format(Radians(pose.heading()).toDegrees().value))
        }
    }
}
