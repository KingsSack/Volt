package dev.kingssack.volt.attachment.drivetrain.pp.swerve

import com.pedropathing.algorithm.Algorithm
import com.pedropathing.api.PoseFactory
import com.pedropathing.follower.Follower
import com.pedropathing.math.Pose
import com.pedropathing.revhub.drivetrains.Swerve
import com.pedropathing.revhub.drivetrains.SwerveConfig
import com.pedropathing.revhub.drivetrains.SwervePod
import com.pedropathing.revhub.localizers.PinpointConfig
import com.pedropathing.revhub.localizers.PinpointLocalizer
import com.qualcomm.robotcore.hardware.HardwareMap
import dev.kingssack.volt.attachment.drivetrain.pp.PedroPathingDrivetrain

/**
 * A swerve [PedroPathingDrivetrain] with a Pinpoint localizer.
 *
 * @param hardwareMap the FTC hardware map
 * @param localizerConfig configuration used by the pinpoint localizer
 * @param drivetrainConfig configuration specific to the swerve drivetrain
 * @param algorithm used by the path follower
 * @param pods used by the serve drivetrain
 * @param poseFactory the pose factory to use
 * @param initialPose the robot's initial pose
 */
class PinpointSwervePedroPathingDrivetrain
@JvmOverloads
constructor(
    hardwareMap: HardwareMap,
    localizerConfig: PinpointConfig,
    drivetrainConfig: SwerveConfig,
    algorithm: Algorithm,
    vararg pods: SwervePod,
    poseFactory: PoseFactory = PoseFactory.radians(),
    initialPose: Pose = poseFactory.of(0.0, 0.0, 0.0),
) :
    PedroPathingDrivetrain(
        Follower(
            PinpointLocalizer(hardwareMap, localizerConfig),
            Swerve(hardwareMap, drivetrainConfig, *pods),
            algorithm,
        ),
        poseFactory,
        initialPose,
    )
