package dev.kingssack.volt.core

import com.acmerobotics.dashboard.canvas.Canvas
import dev.kingssack.volt.util.telemetry.ActionTracer
import kotlin.time.Duration

/**
 * An action that runs one or more child actions.
 *
 * @param name the composite action's name
 * @param timeout the maximum duration the composite action can run before timing out
 * @param tracer the action tracer to trace the composite action
 * @property actions the child actions
 * @property cancelOnPrematureEnd how the composite action handles children that end prematurely
 */
sealed class CompositeAction(
    val actions: List<VoltAction>,
    name: String,
    timeout: Duration? = null,
    val cancelOnPrematureEnd: Boolean = false,
    tracer: ActionTracer = ActionTracer,
) : VoltAction(name, timeout, ALLOW, tracer) {
    protected open var activeActions = mutableSetOf<VoltAction>()

    override fun onComplete(endState: ActionState.Ended, wasRunning: Boolean) = cancelChildren()

    protected fun cancelChildren() {
        val toCancel = activeActions.toList()
        activeActions.clear()
        toCancel.forEach { it.cancel() }
    }
}

/**
 * A [CompositeAction] that runs [actions] sequentially.
 *
 * @param actions the actions to run sequentially
 * @param name the sequence's name
 * @param timeout the maximum duration the sequence can run before timing out
 * @param cancelOnPrematureEnd how the sequence handles children that end prematurely
 * @param tracer the action tracer to trace the composite action
 */
class Sequential(
    actions: List<VoltAction>,
    name: String = "Sequence",
    timeout: Duration? = null,
    cancelOnPrematureEnd: Boolean = false,
    tracer: ActionTracer = ActionTracer,
) : CompositeAction(actions, name, timeout, cancelOnPrematureEnd, tracer) {
    private var index = 0

    override fun onTick(context: ExecutionContext): ActionState {
        // Handle sequence
        val current = actions[index]
        if (!activeActions.contains(current)) {
            if (current.state.value is Running) {
                return ActionState.Failed(
                    IllegalStateException("Action '${current.name}' is already running"),
                )
            }
            activeActions.add(current)
        }

        // Run active child
        when (val state = current.tick(context)) {
            Running,
            Pending -> return Running
            Completed -> {
                activeActions.remove(current)
                index++
            }
            is Ended -> {
                activeActions.remove(current)
                if (cancelOnPrematureEnd) return state
                index++
            }
        }

        // Complete when all actions have ended
        return if (index >= actions.size) Completed else Running
    }

    override fun preview(fieldOverlay: Canvas) {
        for (i in index until actions.size) {
            actions[i].preview(fieldOverlay)
        }
    }
}

/**
 * A [CompositeAction] that runs [actions] in parallel until all of them have ended.
 *
 * @param actions the actions to run in parallel
 * @param name the parallel action's name
 * @param timeout the maximum duration the parallel action can run before timing out
 * @param cancelOnPrematureEnd how the parallel action handles children that end prematurely
 * @param tracer the action tracer to trace the composite action
 */
class Parallel(
    actions: List<VoltAction>,
    name: String = "Parallel",
    timeout: Duration? = null,
    cancelOnPrematureEnd: Boolean = false,
    tracer: ActionTracer = ActionTracer,
) : CompositeAction(actions, name, timeout, cancelOnPrematureEnd, tracer) {
    override var activeActions = actions.toMutableSet()

    override fun onTick(context: ExecutionContext): ActionState {
        activeActions.toList().forEach { action ->
            when (val state = action.tick(context)) {
                Completed -> activeActions.remove(action)
                is Ended -> {
                    activeActions.remove(action)
                    if (cancelOnPrematureEnd) {
                        cancelChildren()
                        return state
                    }
                }
                else -> {}
            }
        }
        // Complete when all actions have ended
        return if (activeActions.isEmpty()) Completed else Running
    }

    override fun preview(fieldOverlay: Canvas) {
        activeActions.toList().forEach { action ->
            action.preview(fieldOverlay)
        }
    }
}

/**
 * A [CompositeAction] that runs [actions] in parallel until one completes.
 *
 * @param actions the actions to race
 * @param name the race's name
 * @param timeout the maximum duration the race can run before timing out
 * @param cancelOnPrematureEnd how the race handles children that end prematurely
 * @param tracer the action tracer to trace the composite action
 */
class Race(
    actions: List<VoltAction>,
    name: String = "Race",
    timeout: Duration? = null,
    cancelOnPrematureEnd: Boolean = false,
    tracer: ActionTracer = ActionTracer,
) : CompositeAction(actions, name, timeout, cancelOnPrematureEnd, tracer) {
    override var activeActions = actions.toMutableSet()

    override fun onTick(context: ExecutionContext): ActionState {
        activeActions.toList().forEach { action ->
            when (val state = action.tick(context)) {
                Completed -> {
                    // Complete when any action has completed
                    cancelChildren()
                    return Completed
                }
                is Ended -> {
                    activeActions.remove(action)
                    if (cancelOnPrematureEnd) {
                        cancelChildren()
                        return state
                    }
                }
                else -> {}
            }
        }
        return if (activeActions.isEmpty()) Completed else Running
    }

    override fun preview(fieldOverlay: Canvas) {
        activeActions.toList().forEach { action ->
            action.preview(fieldOverlay)
        }
    }
}
