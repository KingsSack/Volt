package dev.kingssack.volt.core

import com.acmerobotics.dashboard.FtcDashboard
import com.acmerobotics.dashboard.telemetry.TelemetryPacket
import dev.kingssack.volt.util.telemetry.ActionTracer

/**
 * Schedules and manages the execution of actions.
 *
 * @param dash the dashboard instance to send telemetry to, or null to dashboard telemetry
 */
class ActionScheduler(
    private val dash: FtcDashboard? = FtcDashboard.getInstance(),
    private val tracer: ActionTracer = ActionTracer,
) {
    private val activeActions = linkedSetOf<VoltAction>()

    /** Represents the result of scheduling an action. */
    sealed interface ScheduleResult {
        /** The action was scheduled successfully. */
        data object Scheduled : ScheduleResult

        /** The action was already completed and could not be scheduled. */
        data object AlreadyCompleted : ScheduleResult

        /** The action was already scheduled and could not be scheduled again. */
        data object AlreadyScheduled : ScheduleResult
    }

    /**
     * Schedules [action].
     *
     * @return a [ScheduleResult]
     */
    fun schedule(action: VoltAction): ScheduleResult {
        if (action.isTerminal) return AlreadyCompleted
        if (action in activeActions) return AlreadyScheduled

        activeActions.add(action)
        return Scheduled
    }

    /** Processes the scheduled actions. */
    fun tick(packet: TelemetryPacket = TelemetryPacket()) {
        // Create context
        val context = ExecutionContext(packet)

        // Run actions
        activeActions.toList().forEach { tick(it, context) }

        // Write telemetry
        context(packet) { tracer.writePacket() }
        dash?.sendTelemetryPacket(packet)
    }

    /** Cancels all active actions */
    fun cancelAll() {
        val toCancel = activeActions.toList()
        activeActions.clear()
        toCancel.forEach { it.cancel() }
    }

    private fun tick(
        action: VoltAction,
        context: ExecutionContext,
    ) {
        // Ensure action is still active
        if (action !in activeActions) return

        // Draw action preview
        action.preview(context.packet.fieldOverlay())

        // Tick the action and handle its state
        val state = action.tick(context)

        // Handle completed actions
        if (state.isTerminal) complete(action)
    }

    private fun complete(action: VoltAction): Boolean {
        if (!action.state.value.isTerminal) return false
        return activeActions.remove(action)
    }
}

/** @see ActionScheduler.schedule */
context(scheduler: ActionScheduler)
fun VoltAction.schedule(): ActionScheduler.ScheduleResult = scheduler.schedule(this)
