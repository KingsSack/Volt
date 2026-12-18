package dev.kingssack.volt.opmode

import com.acmerobotics.dashboard.FtcDashboard
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode
import com.qualcomm.robotcore.eventloop.opmode.OpMode
import com.qualcomm.robotcore.hardware.Gamepad
import com.qualcomm.robotcore.hardware.HardwareMap
import dev.frozenmilk.sinister.Scanner.Companion.INDEPENDENT
import dev.frozenmilk.sinister.sdk.opmodes.OpModeScanner
import dev.frozenmilk.sinister.sdk.opmodes.OpModeScanner.RegistrationHelper
import dev.frozenmilk.sinister.targeting.TeamCodeSearch
import dev.kingssack.volt.core.ActionScheduler
import dev.kingssack.volt.robot.Robot
import dev.kingssack.volt.util.EventHandler
import dev.kingssack.volt.util.VoltLogs
import dev.kingssack.volt.util.telemetry.ActionTracer
import java.lang.reflect.Constructor
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Modifier
import org.firstinspires.ftc.robotcore.external.Telemetry
import org.firstinspires.ftc.robotcore.internal.opmode.OpModeMeta

/**
 * Base class for Volt's OpModes
 *
 * @param R the [robot] type
 */
abstract class VoltOpMode<R : Robot>(tracer: ActionTracer = ActionTracer) {
    /** The robot instance. */
    protected abstract val robot: R

    /** The dashboard instance to send telemetry to, or null to disable dashboard telemetry. */
    protected val dash: FtcDashboard? = FtcDashboard.getInstance()

    /** The action scheduler for scheduling and managing actions. */
    protected val scheduler = ActionScheduler(dash, tracer)

    /** The event handler for processing events and running actions. */
    protected val eventHandler = EventHandler()

    /** Code to run when the op mode begins. */
    open fun begin() {
        while (opModeIsActive()) tick()
    }

    /** Code to run every loop while the op mode is active. */
    open fun tick() {
        // Handle events
        context(scheduler) { eventHandler() }

        // Handle actions
        scheduler.tick()

        // Handle robot
        context(telemetry) { robot.update() }
    }

    /** Optional code to run when the op mode ends. */
    open fun end() {
        scheduler.cancelAll()
    }

    /** Used to get hardware instances. */
    protected val hardwareMap: HardwareMap = OpModeInfoHolder.hardwareMap!!

    /** Used to display information on the driver station. */
    protected val telemetry: Telemetry = OpModeInfoHolder.telemetry!!

    /** Used to get information from gamepad one. */
    protected val gamepad1: Gamepad = OpModeInfoHolder.gamepad1!!

    /** Used to get information from gamepad two. */
    protected val gamepad2: Gamepad = OpModeInfoHolder.gamepad2!!

    /** Used to share information across opmodes. */
    protected val blackboard: MutableMap<String, Any> = OpModeInfoHolder.blackboard!!

    /** Used to check if the opmode is currently in the init phase. */
    protected fun opModeInInit() = OpModeInfoHolder.opModeInInit!!()

    /** Used to check if the opmode is currently active. */
    protected fun opModeIsActive() = OpModeInfoHolder.isActiveFunction!!()

    private object OpModeInfoHolder {
        var isActiveFunction: (() -> Boolean)? = null
        var hardwareMap: HardwareMap? = null
        var telemetry: Telemetry? = null
        var gamepad1: Gamepad? = null
        var gamepad2: Gamepad? = null
        var blackboard: MutableMap<String, Any>? = null
        var opModeInInit: (() -> Boolean)? = null
    }

    // Runtime reflection to call register functions in opmodes
    class VoltRegistrationHelper(val h: RegistrationHelper) {
        private class InternalOpMode<R : Robot>(val opModeBuilder: () -> VoltOpMode<R>) :
            LinearOpMode() {
            override fun runOpMode() {
                telemetry.update()
                VoltOpModeWrapper.initializeOpMode()

                OpModeInfoHolder.blackboard = blackboard
                OpModeInfoHolder.telemetry = telemetry
                OpModeInfoHolder.hardwareMap = hardwareMap
                OpModeInfoHolder.isActiveFunction = { this.opModeIsActive() }
                OpModeInfoHolder.gamepad1 = gamepad1
                OpModeInfoHolder.gamepad2 = gamepad2
                OpModeInfoHolder.opModeInInit = { this.opModeInInit() }

                val opMode = opModeBuilder()
                VoltOpModeWrapper.postInitializeOpMode(opMode, opMode.robot, opMode.javaClass)

                waitForStart()
                try {
                    opMode.begin()
                } finally {
                    try {
                        opMode.end()
                    } catch (_: Exception) {}
                }
            }
        }

        fun register(c: Constructor<VoltOpMode<*>>, meta: OpModeMeta) {
            h.register(
                meta,
                InternalOpMode {
                    try {
                        c.newInstance()
                    } catch (e: InvocationTargetException) {
                        // Always catch InvocationTargetExceptions or they will crash the robot
                        throw e.cause!!
                    }
                },
            )
        }

        fun register(c: () -> VoltOpMode<*>, meta: OpModeMeta) {
            h.register(
                meta,
                InternalOpMode {
                    try {
                        c()
                    } catch (e: InvocationTargetException) {
                        // Always catch InvocationTargetExceptions or they will crash the robot
                        throw e.cause!!
                    }
                },
            )
        }
    }

    abstract class Registrar {
        abstract fun register(
            registrationHelper: VoltRegistrationHelper,
            clazz: Class<VoltOpMode<*>>,
        )
    }

    @Suppress("unused")
    private object Scan : OpModeScanner() {
        override val loadAdjacencyRule = INDEPENDENT
        override val unloadAdjacencyRule = INDEPENDENT
        override val targets = TeamCodeSearch()

        override fun scan(
            loader: ClassLoader,
            cls: Class<*>,
            registrationHelper: RegistrationHelper,
        ) {
            try {
                val voltHelper = VoltRegistrationHelper(registrationHelper)

                if (
                    VoltOpMode::class.java.isAssignableFrom(cls) &&
                        !Modifier.isAbstract(cls.modifiers)
                ) {
                    var c = cls
                    while (c !== VoltOpMode::class.java) {
                        val registrar =
                            (c.declaredClasses
                                .firstOrNull { cls ->
                                    Registrar::class.java.isAssignableFrom(cls) &&
                                        cls.fields.any { it.name == "INSTANCE" }
                                }
                                ?.getDeclaredField("INSTANCE")
                                ?.get(null))
                                as Registrar?
                        if (registrar !== null) {
                            @Suppress("UNCHECKED_CAST")
                            registrar.register(voltHelper, cls as Class<VoltOpMode<*>>)
                            return
                        }
                        c = c.superclass as Class<*>
                    }
                }
            } catch (e: Exception) {
                VoltLogs.log("Error registering opmodes: ${e.message}")
                registrationHelper.register(
                    OpModeMeta.Builder()
                        .setFlavor(OpModeMeta.Flavor.AUTONOMOUS)
                        .setName("Error: $e")
                        .build(),
                    object : OpMode() {
                        override fun init() {}

                        override fun loop() {}
                    },
                )
            }
        }
    }
}
