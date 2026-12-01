package dev.kingssack.volt.util.telemetry

import com.acmerobotics.dashboard.telemetry.TelemetryPacket
import java.util.concurrent.ConcurrentHashMap
import org.firstinspires.ftc.robotcore.external.Telemetry

/** [ActionTracer] is a singleton object that traces the execution of actions. */
object ActionTracer {
    private const val MAX_TRACE_SIZE = 100
    private val trace = mutableListOf<TracedAction>()
    private val running = ConcurrentHashMap.newKeySet<TracedAction>()
    private val failed = ConcurrentHashMap.newKeySet<TracedAction>()

    /** Clears the action trace and running/failed actions. */
    fun clear() {
        running.clear()
        failed.clear()
        trace.clear()
    }

    /** Marks an action as running. */
    context(action: TracedAction)
    fun markRunning() {
        trace.add(action)
        if (trace.size > MAX_TRACE_SIZE) {
            trace.removeAt(0)
        }

        running.add(action)
    }

    /** Marks an action as completed. */
    context(action: TracedAction)
    fun markCompleted() {
        running.remove(action)
    }

    /** Marks an action as failed. */
    context(action: TracedAction)
    fun markFailed() {
        running.remove(action)
        failed.add(action)
    }

    /** Writes the action trace to the telemetry. */
    context(telemetry: Telemetry)
    fun writeTelemetry(): Unit =
        with(telemetry) {
            if (failed.isNotEmpty()) {
                addLine("=== Failed Actions ===")
                failed
                    .toList()
                    .sortedBy { it.startTime }
                    .forEachIndexed { i, action ->
                        addData("[$i]", "${action.label} - ${action.error}")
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
                    .sortedBy { it.startTime }
                    .forEachIndexed { i, action ->
                        addData("[$i]", "${action.label} (${action.elapsedMs}ms)")
                    }
            }
        }

    /** Writes the action trace to a telemetry packet. */
    context(packet: TelemetryPacket)
    fun writePacket() {
        trace.forEachIndexed { i, action ->
            packet.put("action/$i/${action.label}", action.elapsedMs)
        }
    }
}
