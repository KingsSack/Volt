package dev.kingssack.volt.util.telemetry

import com.acmerobotics.dashboard.telemetry.TelemetryPacket
import dev.kingssack.volt.core.ActionState
import dev.kingssack.volt.core.VoltAction
import org.firstinspires.ftc.robotcore.external.Telemetry
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/** [ActionTracer] is a singleton object that traces the execution of actions. */
object ActionTracer {
    private const val MAX_TRACE_SIZE = 100
    private val trace = CopyOnWriteArrayList<VoltAction>()
    private val running = ConcurrentHashMap.newKeySet<VoltAction>()
    private val failed = ConcurrentHashMap.newKeySet<Pair<VoltAction, String>>()

    /** Clears the action trace and running/failed actions. */
    fun clear() {
        running.clear()
        failed.clear()
        trace.clear()
    }

    /** Marks an action as running. */
    context(action: VoltAction)
    fun markRunning() {
        trace.add(action)
        if (trace.size > MAX_TRACE_SIZE) {
            trace.removeAt(0)
        }

        running.add(action)
    }

    /** Marks an action as ended. */
    context(action: VoltAction)
    fun markEnded(endState: ActionState) {
        when (endState) {
            Completed -> markCompleted()
            TimedOut -> markCanceled()
            Interrupted -> markCanceled()
            Canceled -> markCanceled()
            is Failed -> markFailed(endState.error?.message ?: "Unknown error")
            else -> {}
        }
    }

    /** Marks an action as completed. */
    context(action: VoltAction)
    fun markCompleted() {
        running.remove(action)
    }

    /** Marks an action as canceled. */
    context(action: VoltAction)
    fun markCanceled() {
        running.remove(action)
    }

    /** Marks an action as failed. */
    context(action: VoltAction)
    fun markFailed(error: String) {
        running.remove(action)
        failed.add(action to error)
    }

    /** Writes the action trace to the telemetry. */
    context(telemetry: Telemetry)
    fun writeTelemetry(): Unit =
        with(telemetry) {
            if (failed.isNotEmpty()) {
                addLine("=== Failed Actions ===")
                failed
                    .toList()
                    .sortedBy { it.first.started }
                    .forEachIndexed { i, [action, error] ->
                        addData("[$i]", "${action.name} - $error")
                    }
                addLine()
            }

            addLine("=== Running Actions ===")
            addLine()

            if (running.isEmpty()) {
                addLine("None")
            } else {
                running
                    .toList()
                    .sortedBy { it.started }
                    .forEachIndexed { i, action ->
                        addData("[$i]", "${action.name} (${action.elapsed})")
                    }
            }
        }

    /** Writes the action trace to a telemetry packet. */
    context(packet: TelemetryPacket)
    fun writePacket() {
        trace.forEachIndexed { i, action ->
            packet.put("action/$i/${action.name}", action.elapsed)
        }
    }
}
