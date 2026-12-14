package dev.kingssack.volt.core

import com.acmerobotics.dashboard.canvas.Canvas
import com.acmerobotics.dashboard.telemetry.TelemetryPacket
import com.acmerobotics.roadrunner.Action
import com.acmerobotics.roadrunner.ParallelAction
import com.acmerobotics.roadrunner.RaceAction
import com.acmerobotics.roadrunner.SequentialAction
import dev.kingssack.volt.util.telemetry.ActionTracer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** How to handle conflicts between actions in an attachment. */
enum class ConflictPolicy {
    /** Interrupt the current action and start the new one. */
    INTERRUPT,
    /** Ignore the new action and continue the current one. */
    IGNORE,
    /** Fail the new action and continue the current one. */
    FAIL,
    /** Allow both actions to run concurrently. */
    ALLOW,
}

/** Represents the state of an action. */
sealed interface ActionState {
    /** The action is pending and has not started yet. */
    data object Pending : ActionState

    /** The action is currently running. */
    data object Running : ActionState

    /** Marker for terminal states: the action will never leave them. */
    sealed interface Ended : ActionState

    /** The action was skipped and never ran. */
    data object Skipped : Ended

    /** The action has finished successfully. */
    data object Completed : Ended

    /** The action timed out. */
    data object TimedOut : Ended

    /** The action was interrupted by another action. */
    data object Interrupted : Ended

    /** The action was canceled. */
    data object Canceled : Ended

    /** The action failed. */
    data class Failed(val error: Throwable? = null) : Ended

    /** Whether the action is in a terminal state. */
    val isTerminal
        get() = this is Ended
}

/** The result of a potential conflict between an action and one or more other actions. */
sealed interface ConflictResult {
    /** The action interrupts [actions]. */
    data class Interrupt(val actions: Set<VoltAction>) : ConflictResult

    /** The action is ignored. */
    data object Ignore : ConflictResult

    /** The action fails. */
    data object Fail : ConflictResult

    /** There was no conflict. */
    data object None : ConflictResult
}

/**
 * Context for an action's execution.
 *
 * @property packet the telemetry packet to use for telemetry
 */
class ExecutionContext
internal constructor(
    val packet: TelemetryPacket,
)

/**
 * Base class for all actions in Volt.
 *
 * @param tracer the action tracer to trace this action
 * @property name the action's name
 * @property timeout the maximum duration the action is allowed to run before timing out
 * @property conflictPolicy how to handle conflicts with other actions
 */
abstract class VoltAction(
    val name: String,
    val timeout: Duration? = null,
    val conflictPolicy: ConflictPolicy = ConflictPolicy.INTERRUPT,
    private val tracer: ActionTracer = ActionTracer,
) : Action {
    private val _state = MutableStateFlow<ActionState>(Pending)
    /** The current state of the action. */
    val state: StateFlow<ActionState> = _state.asStateFlow()

    /** The time the action started, or null if it has not started yet. */
    var started: TimeSource.Monotonic.ValueTimeMark? = null
        private set

    /** The time the action ended, or null if it has not ended yet. */
    var ended: TimeSource.Monotonic.ValueTimeMark? = null
        private set

    /** The duration the action has been running, or 0 if it has not started yet. */
    val elapsed: Duration
        get() =
            when {
                started == null -> 0.seconds
                ended != null -> ended!! - started!!
                else -> started!!.elapsedNow()
            }

    /** Whether the action has been canceled. */
    val isCanceled
        get() = state.value is Canceled

    /** Whether the action has ended (completed, timed out, interrupted, canceled, or failed). */
    val isTerminal
        get() = state.value.isTerminal

    final override fun run(p: TelemetryPacket): Boolean {
        val result = tick(ExecutionContext(p))
        if (result is Failed) throw result.error ?: IllegalStateException("Action '$name' failed")
        return result is Running
    }

    internal fun tick(context: ExecutionContext): ActionState {
        if (isTerminal) return state.value

        try {
            // Handle conflicts and start the action if it hasn't started yet
            if (state.value is Pending) {
                when (val conflict = handleConflicts()) {
                    is Interrupt -> conflict.actions.forEach { it.interrupt() }
                    Ignore -> return end(Skipped)
                    Fail ->
                        return end(
                            ActionState.Failed(
                                IllegalStateException(
                                    "Action '$name' conflicted with another action",
                                ),
                            ),
                        )
                    None -> {}
                }
                start(context)
                if (state.value.isTerminal) return state.value
            }

            // Check for timeout
            if (timeout != null && elapsed > timeout) return end(TimedOut)

            // Run action's tick logic
            val next = onTick(context)

            // Ensure that the action hasn't ended during the tick logic
            if (isTerminal) return state.value

            return when (next) {
                Running -> Running
                Pending -> error("Action '$name' failed")
                is Ended -> end(next)
            }
        } catch (e: InterruptedException) {
            cancel()
            throw e
        } catch (e: Error) {
            cancel()
            throw e
        } catch (e: Exception) {
            if (isTerminal) throw e
            return end(ActionState.Failed(e))
        }
    }

    internal fun cancel() = end(Canceled)

    internal fun fail(error: Throwable) = end(ActionState.Failed(error))

    internal fun interrupt() = end(ActionState.Interrupted)

    private fun start(context: ExecutionContext) {
        beforeStart()
        _state.value = Running
        started = TimeSource.Monotonic.markNow()
        tracer.markRunning()
        onStart(context)
    }

    private fun end(endState: ActionState.Ended): ActionState {
        if (isTerminal) return state.value

        val wasRunning = (state.value is Running)
        _state.value = endState

        try {
            when (endState) {
                Completed -> onComplete(endState)
                Skipped -> onCancel(wasRunning)
                TimedOut -> onTimeout()
                Interrupted -> onCancel(wasRunning, true)
                Canceled -> onCancel(wasRunning)
                is Failed -> {
                    try {
                        onComplete(endState)
                    } catch (e: Throwable) {
                        (state.value as ActionState.Failed).error?.addSuppressed(e)
                    }
                }
            }
        } finally {
            if (wasRunning) {
                ended = TimeSource.Monotonic.markNow()
                tracer.markEnded(endState)
            }
            onEnd(endState)
        }
        return state.value
    }

    /** Called when the action is being scheduled. */
    protected open fun handleConflicts(): ConflictResult = None

    /** Called before the action starts. */
    protected open fun beforeStart() {}

    /** Called when the action starts. */
    protected open fun onStart(context: ExecutionContext) {}

    /** Called every tick of the action. */
    protected abstract fun onTick(context: ExecutionContext): ActionState

    /** Called when the action times out. */
    protected open fun onTimeout() {}

    /** Called when the action completes, regardless of if it succeeded or failed. */
    protected open fun onComplete(endState: ActionState.Ended) {}

    /** Called when the action is canceled. */
    protected open fun onCancel(wasRunning: Boolean, wasInterrupted: Boolean = false) {}

    /** Called when the action ends. */
    protected open fun onEnd(endState: ActionState.Ended) {}
}

/** Cancels [action] and all of its child actions. */
internal fun cancelActionTree(action: Action) {
    when (action) {
        is VoltAction -> {
            action.cancel()
        }
        is SequentialAction -> {
            action.initialActions.forEach { cancelActionTree(it) }
        }
        is ParallelAction -> {
            action.initialActions.forEach { cancelActionTree(it) }
        }
        is RaceAction -> {
            action.actions.forEach { cancelActionTree(it) }
        }
    }
}

/**
 * Converts a RoadRunner [Action] to a [VoltAction].
 *
 * @param name the name of the action to use in telemetry
 * @param timeout the maximum duration the action is allowed to run for before timing out
 * @param conflictPolicy how to handle conflicts with other actions using the same domains
 * @param tracer the action tracer to use for telemetry
 */
fun Action.toVoltAction(
    name: String,
    timeout: Duration? = null,
    conflictPolicy: ConflictPolicy = ConflictPolicy.INTERRUPT,
    tracer: ActionTracer = ActionTracer,
) =
    this as? VoltAction
        ?: object : VoltAction(name, timeout, conflictPolicy, tracer) {
            val inner = this@toVoltAction

            override fun onTick(context: ExecutionContext): ActionState =
                if (inner.run(context.packet)) Running else Completed

            override fun preview(fieldOverlay: Canvas) = inner.preview(fieldOverlay)

            override fun onCancel(wasRunning: Boolean, wasInterrupted: Boolean) =
                cancelActionTree(inner)

            override fun onTimeout() = cancelActionTree(inner)

            override fun onComplete(endState: ActionState.Ended) = cancelActionTree(inner)
        }
