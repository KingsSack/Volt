package dev.kingssack.volt.util

import dev.kingssack.volt.core.ActionScheduler
import dev.kingssack.volt.core.VoltActionBuilder
import dev.kingssack.volt.core.schedule

/** Handles [Event] bindings. */
class EventHandler {
    private data class Binding<P>(
        val configurator: VoltActionBuilder.(P) -> Unit,
    )

    private val bindings = mutableMapOf<Event<*>, MutableList<Binding<*>>>()

    /** Binds an action [block] to the given [event]. */
    fun <P> bind(event: Event<P>, block: VoltActionBuilder.(P) -> Unit) {
        bindings.getOrPut(event) { mutableListOf() }.add(Binding(block))
    }

    private var started = false

    context(scheduler: ActionScheduler)
    private fun processEvents() {
        // Process all events and schedule actions for those that are triggered
        bindings.forEach { [event, eventBindings] ->
            // Determine if the event is triggered
            val triggered =
                when (event) {
                    is Event.AutonomousEvent.Start -> !started
                    else -> event.shouldTrigger()
                }

            // Schedule actions for the triggered event
            if (triggered) {
                eventBindings.forEach { binding ->
                    // Cast the binding to the correct type and configure the action builder
                    @Suppress("UNCHECKED_CAST") val typedBinding = binding as Binding<Any?>

                    // Configure the action builder with the event parameter and schedule the action
                    val builder = VoltActionBuilder("Event ($event)")
                    builder
                        .apply { typedBinding.configurator(builder, event.parameter) }
                        .build()
                        .schedule()
                }
            }
        }

        // Mark the event handler as started after processing events for the first time
        if (!started) started = true
    }

    /** Processes triggered events and runs active actions. Should be called every loop. */
    context(scheduler: ActionScheduler)
    internal operator fun invoke() {
        processEvents()
    }
}
