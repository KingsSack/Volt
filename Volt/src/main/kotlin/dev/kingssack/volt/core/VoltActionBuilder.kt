package dev.kingssack.volt.core

import com.acmerobotics.roadrunner.InstantAction
import com.acmerobotics.roadrunner.SleepAction
import dev.kingssack.volt.robot.Robot
import dev.kingssack.volt.util.telemetry.ActionTracer
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@DslMarker @Target(CLASS, TYPE) annotation class VoltActionDsl

@VoltActionDsl object ActionCallbackScope

/**
 * Builder for creating complex action sequences for a [Robot]
 *
 * @param name the name of the action sequence
 * @param timeout the maximum duration the action is allowed to run for before timing out
 * @param cancelOnPrematureEnd how the action should handle skipped, timed out, interrupted,
 *   canceled, and failed children
 * @param tracer the action tracer to trace the action
 */
@VoltActionDsl
class VoltActionBuilder
internal constructor(
    val name: String = "Sequence",
    val timeout: Duration? = null,
    val cancelOnPrematureEnd: Boolean = false,
    private val tracer: ActionTracer = ActionTracer,
) {
    internal val actions = mutableListOf<VoltAction>()

    /** Adds [action] to the current sequence. */
    fun add(action: VoltAction) {
        actions.add(action)
    }

    /** Adds a [VoltAction] to the current sequence. */
    operator fun VoltAction.unaryPlus() {
        add(this)
    }

    /** Adds a [VoltAction] that runs until [duration] has elapsed to the current sequence. */
    fun wait(duration: Duration) =
        add(
            SleepAction(duration.toDouble(SECONDS))
                .toVoltAction(name = "Wait $duration", tracer = tracer),
        )

    /** @see wait */
    fun wait(seconds: Double) = wait(seconds.seconds)

    /**
     * Adds a parallel block of actions that will run simultaneously and completes after all actions
     * are done.
     *
     * @param name the name of the parallel action
     * @param timeout the maximum duration the actions is allowed to run for before timing out
     * @param cancelOnPrematureEnd how the parallel action should handle skipped, timed out,
     *   interrupted, canceled, and failed children
     */
    @JvmOverloads
    fun parallel(
        name: String = "Parallel",
        timeout: Duration? = null,
        cancelOnPrematureEnd: Boolean = this.cancelOnPrematureEnd,
        block: VoltActionBuilder.() -> Unit,
    ) = add(Parallel(extractActions(block), name, timeout, cancelOnPrematureEnd, tracer))

    /**
     * Adds a race block of actions that will run simultaneously and completes after one action is
     * done.
     *
     * @param name the name of the race action
     * @param timeout the maximum duration the race is allowed to run for before timing out
     * @param cancelOnPrematureEnd how the race should handle skipped, timed out, interrupted,
     *   canceled, and failed children
     */
    @JvmOverloads
    fun race(
        name: String = "Race",
        timeout: Duration? = null,
        cancelOnPrematureEnd: Boolean = this.cancelOnPrematureEnd,
        block: VoltActionBuilder.() -> Unit,
    ) = add(Race(extractActions(block), name, timeout, cancelOnPrematureEnd, tracer))

    /**
     * Adds a sequential block of actions that will run one after another.
     *
     * @param name the name of the sequential action
     * @param timeout the maximum duration the sequence is allowed to run for before timing out
     * @param cancelOnPrematureEnd how the sequence should handle skipped, timed out, interrupted,
     *   canceled, and failed children
     */
    @JvmOverloads
    fun sequence(
        name: String = "Sequence",
        timeout: Duration? = null,
        cancelOnPrematureEnd: Boolean = this.cancelOnPrematureEnd,
        block: VoltActionBuilder.() -> Unit,
    ) = add(Sequential(extractActions(block), name, timeout, cancelOnPrematureEnd, tracer))

    /**
     * Adds an instant action that executes a block of code immediately.
     *
     * @param name the name of the instant action
     */
    @JvmOverloads
    fun instant(name: String = "Instant", block: ActionCallbackScope.() -> Unit) {
        add(
            InstantAction { ActionCallbackScope.block() }
                .toVoltAction(name = name, tracer = tracer),
        )
    }

    /**
     * Adds a custom [LifecycleAction] implementation.
     *
     * @param name the name of the lifecycle action
     */
    @JvmOverloads
    fun lifecycle(name: String = "Action", block: LifecycleActionBuilder.() -> Unit) {
        add(LifecycleActionBuilder().apply(block).build(name = name, tracer = tracer))
    }

    /** Adds a custom [LifecycleAction] implementation. */
    @Deprecated(
        message = "Use lifecycle() instead",
        replaceWith = ReplaceWith("lifecycle(name, block)"),
        level = DeprecationLevel.WARNING,
    )
    @JvmOverloads
    fun action(name: String = "Action", block: LifecycleActionBuilder.() -> Unit) =
        lifecycle(name, block)

    private fun extractActions(block: VoltActionBuilder.() -> Unit) =
        VoltActionBuilder(name = name, tracer = tracer).apply(block).actions

    internal fun build(): VoltAction =
        Sequential(actions, name, timeout, cancelOnPrematureEnd, tracer)
}

/**
 * Creates a [VoltAction] using [VoltActionBuilder].
 *
 * @param name the constructed action's name
 * @param timeout the maximum duration the action is allowed to run for before timing out
 * @param cancelOnPrematureEnd how the action should handle skipped, timed out, interrupted,
 *   canceled, and failed children
 * @param tracer the action tracer to trace the action
 */
@JvmOverloads
fun voltAction(
    name: String,
    timeout: Duration? = null,
    cancelOnPrematureEnd: Boolean = false,
    tracer: ActionTracer = ActionTracer,
    block: VoltActionBuilder.() -> Unit,
) =
    VoltActionBuilder(
            name,
            timeout,
            cancelOnPrematureEnd,
            tracer,
        )
        .apply(block)
        .build()
