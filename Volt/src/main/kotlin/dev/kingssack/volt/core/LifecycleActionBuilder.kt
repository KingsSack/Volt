package dev.kingssack.volt.core

import com.acmerobotics.dashboard.telemetry.TelemetryPacket
import dev.kingssack.volt.util.telemetry.ActionTracer
import kotlin.time.Duration

/** [LifecycleActionBuilder] is a DSL builder for creating [LifecycleAction] classes. */
@VoltActionDsl
class LifecycleActionBuilder {
    private var conflictHandling: () -> ConflictResult = { None }
    private var preInit: (VoltAction) -> Unit = {}
    private var init: () -> Unit = {}
    private var until: TelemetryPacket.() -> Boolean = { true }
    private var cleanup: () -> Unit = {}
    private var end: (VoltAction, ActionState.Ended) -> Unit = { _, _ -> }
    private var onTimeout: () -> Unit = {}

    /** The action's timeout. */
    var timeout: Duration? = null

    internal fun preInit(block: (VoltAction) -> Unit) {
        preInit = block
    }

    internal fun end(block: (VoltAction, ActionState.Ended) -> Unit) {
        end = block
    }

    /**
     * Sets the block that handles potential conflicts between the action and one or more other
     * actions.
     */
    fun conflictHandling(block: ActionCallbackScope.() -> ConflictResult) {
        conflictHandling = { ActionCallbackScope.block() }
    }

    /** Sets the block that initializes the action. */
    fun init(block: ActionCallbackScope.() -> Unit) {
        init = { ActionCallbackScope.block() }
    }

    /** Sets the block that checks whether the action should complete. */
    fun until(block: (@VoltActionDsl TelemetryPacket).() -> Boolean) {
        until = block
    }

    /** Sets the block that checks whether the action should complete. */
    @Deprecated(
        message = "Use until() instead",
        replaceWith = ReplaceWith("until(block)"),
        level = DeprecationLevel.WARNING,
    )
    fun loop(block: (@VoltActionDsl TelemetryPacket).() -> Boolean) = until(block)

    /**
     * Sets the block that cleans up the action when it completes, does not run if the action is
     * interrupted.
     */
    fun cleanup(block: ActionCallbackScope.() -> Unit) {
        cleanup = { ActionCallbackScope.block() }
    }

    /** Sets the block that is called when the action times out. */
    fun onTimeout(block: ActionCallbackScope.() -> Unit) {
        onTimeout = { ActionCallbackScope.block() }
    }

    internal fun build(
        name: String,
        conflictPolicy: ConflictPolicy = ConflictPolicy.INTERRUPT,
        tracer: ActionTracer = ActionTracer,
    ) =
        LifecycleAction(
            name,
            timeout,
            conflictPolicy,
            tracer,
            conflictHandling,
            preInit,
            init,
            until,
            cleanup,
            end,
            onTimeout,
        )
}
