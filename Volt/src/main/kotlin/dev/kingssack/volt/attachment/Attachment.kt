package dev.kingssack.volt.attachment

import dev.kingssack.volt.core.ConflictPolicy
import dev.kingssack.volt.core.ConflictResult
import dev.kingssack.volt.core.LifecycleActionBuilder
import dev.kingssack.volt.core.VoltAction
import dev.kingssack.volt.util.telemetry.ActionTracer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.firstinspires.ftc.robotcore.external.Telemetry

/** Represents the state of an attachment. */
sealed interface AttachmentState {
    /** The attachment is idle and no actions are running. */
    data object Idle : AttachmentState

    /** The attachment is currently running an action. */
    data object Running : AttachmentState

    /** The attachment has encountered an [error]. */
    data class Fault(val error: Throwable) : AttachmentState
}

/**
 * Base class for all attachments in the robot system.
 *
 * @param tracer the action tracer to trace actions created by this attachment
 * @property name the name of the attachment to use in telemetry
 * @property defaultConflictPolicy the default [ConflictPolicy] to use for actions created by this
 *   attachment
 */
abstract class Attachment
@JvmOverloads
constructor(
    val name: String,
    val defaultConflictPolicy: ConflictPolicy = INTERRUPT,
    private val tracer: ActionTracer = ActionTracer,
) {
    private val _state = MutableStateFlow<AttachmentState>(AttachmentState.Idle)
    /** The attachment's current state. */
    val state: StateFlow<AttachmentState> = _state.asStateFlow()

    private var lastFaultHash: Int? = null

    /** Sets the state of the attachment to [newState]. */
    @Deprecated(
        message = "Use active and ConflictPolicy to manage state instead",
        level = DeprecationLevel.WARNING,
    )
    protected fun setState(newState: AttachmentState) {
        _state.value = newState
    }

    /** Refreshes the state of the attachment based on its current conditions. */
    @Deprecated(
        message = "Use active and ConflictPolicy to manage state instead",
        level = DeprecationLevel.WARNING,
    )
    protected fun refreshState() {
        _state.value =
            when {
                fault != null -> AttachmentState.Fault(fault!!)
                active -> AttachmentState.Running
                else -> AttachmentState.Idle
            }
    }

    /** Checks if the attachment is currently busy (Running). */
    @Deprecated(
        message = "Use active instead",
        replaceWith = ReplaceWith("isActive"),
        level = DeprecationLevel.WARNING,
    )
    fun isBusy() = state.value is AttachmentState.Running

    /** Checks if the attachment is currently in a faulted state. */
    @Deprecated(
        message = "Use fault instead",
        replaceWith = ReplaceWith("fault != null"),
        level = DeprecationLevel.WARNING,
    )
    fun isFaulted() = state.value is AttachmentState.Fault

    /** Ensures the attachment is in the Idle state, throwing an exception if not. */
    @Deprecated(
        message = "Use ConflictPolicy or active instead instead",
        replaceWith =
            ReplaceWith(
                $$"check(!active) { \"Attachment $name is not ready. Current state: ${state.value}\" }",
            ),
        level = DeprecationLevel.WARNING,
    )
    fun requireReady() =
        check(state.value is AttachmentState.Idle) {
            "Attachment $name is not ready. Current state: ${state.value}"
        }

    /** The attachment's currently active actions */
    val activeActions = mutableSetOf<VoltAction>()

    /** Whether the attachment has any active actions */
    val active
        get() = activeActions.isNotEmpty()

    /** The attachment's fault */
    var fault: Throwable? = null
        protected set

    /** Clears the fault, if one exists. */
    protected fun clearFault() {
        fault = null
        refreshState()
    }

    /**
     * Creates an action using the [LifecycleActionBuilder].
     *
     * @param name the name of the [VoltAction]
     * @param conflictPolicy the [ConflictPolicy] to use for this action
     * @return a [VoltAction] that can be executed by an OpMode
     */
    @JvmOverloads
    protected fun action(
        name: String,
        conflictPolicy: ConflictPolicy = defaultConflictPolicy,
        block: LifecycleActionBuilder.() -> Unit,
    ): VoltAction =
        LifecycleActionBuilder()
            .apply {
                conflictHandling {
                    if (!active) return@conflictHandling None
                    when (conflictPolicy) {
                        ConflictPolicy.INTERRUPT -> ConflictResult.Interrupt(activeActions.toSet())
                        IGNORE -> Ignore
                        ConflictPolicy.FAIL -> Fail
                        ALLOW -> None
                    }
                }
            }
            .apply(block)
            .apply {
                preInit { action ->
                    activeActions.add(action)
                    refreshState()
                }

                end { action, ended ->
                    activeActions.remove(action)
                    if (ended is Failed) {
                        fault = (action.state.value as Failed).error
                    }
                    refreshState()
                }
            }
            .build(name, conflictPolicy, tracer)

    /** Updates the telemetry with the current state of the attachment. */
    context(telemetry: Telemetry)
    open fun update() {
        with(telemetry) {
            addLine("$name-->")
            addData("State", state.value)
            (state.value as? AttachmentState.Fault)?.let { fault ->
                val hash = fault.error.message.hashCode()
                if (lastFaultHash != hash) {
                    addData("Error", fault.error.message ?: "Unknown")
                    fault.error.stackTrace.take(2).forEachIndexed { i, line ->
                        addData("Stack_$i", line.toString())
                    }
                    lastFaultHash = hash
                }
            } ?: run { lastFaultHash = null }
        }
    }

    /** Stops the attachment and resets its state to Idle. */
    @Deprecated(
        message = "Use active and ConflictPolicy to manage state instead",
        level = DeprecationLevel.WARNING,
    )
    open fun stop() {
        activeActions.toList().forEach { it.cancel() }
        refreshState()
    }
}
