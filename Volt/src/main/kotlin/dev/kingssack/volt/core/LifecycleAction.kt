package dev.kingssack.volt.core

import com.acmerobotics.dashboard.telemetry.TelemetryPacket
import dev.kingssack.volt.util.telemetry.ActionTracer
import kotlin.time.Duration

/**
 * A [LifecycleAction] is a [VoltAction] that has a lifecycle defined by the
 * [LifecycleActionBuilder].
 *
 * @param name the name of the action
 * @param timeout the maximum duration the action is allowed to run before timing out
 * @param conflictPolicy how to handle conflicts with other actions
 * @param tracer the action tracer to trace this action
 * @param preInit the block that runs before the action is initialized
 * @param init the block that initializes the action
 * @param until the block that checks whether the action should complete
 * @param cleanup the block that cleans up the action when it completes, does not run if the action
 *   is interrupted
 * @param end the block that runs after the action ends
 * @param onTimeout the block that is called when the action times out
 * @property conflictPolicy how to handle conflicts with other actions using the same domains
 */
internal class LifecycleAction(
    name: String,
    timeout: Duration?,
    conflictPolicy: ConflictPolicy,
    tracer: ActionTracer = ActionTracer,
    private val conflictHandling: () -> ConflictResult,
    private val preInit: (VoltAction) -> Unit,
    private val init: () -> Unit,
    private val until: TelemetryPacket.() -> Boolean,
    private val cleanup: () -> Unit,
    private val end: (VoltAction, ActionState.Ended) -> Unit,
    private val onTimeout: () -> Unit,
) : VoltAction(name, timeout, conflictPolicy, tracer) {
    private var cleanedUp = false

    override fun handleConflicts() = conflictHandling()

    override fun beforeStart() = preInit(this)

    override fun onStart(context: ExecutionContext) = init()

    override fun onTick(context: ExecutionContext): ActionState {
        val done = until(context.packet)
        return if (done) Completed else Running
    }

    override fun onComplete(endState: ActionState.Ended, wasRunning: Boolean) {
        when (endState) {
            Completed -> runCleanupOnce()
            TimedOut -> {
                runCleanupOnce()
                onTimeout()
            }
            Canceled -> if (wasRunning) runCleanupOnce()
            else -> {}
        }
    }

    override fun afterComplete(endState: ActionState.Ended) = end(this, endState)

    private fun runCleanupOnce() {
        if (!cleanedUp) {
            cleanedUp = true
            cleanup()
        }
    }
}
