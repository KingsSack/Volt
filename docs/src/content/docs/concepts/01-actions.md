---
title: What are Actions
---

[Actions](https://rr.brott.dev/docs/v1-0/actions/) is a concept from [RoadRunner](https://rr.brott.dev/), another
library for FTC

> Actions help you define simple behaviors that are easy to combine into large routines.

## Actions in Volt

Actions encapsulate all logic that controls your [Robot](../../guides/01-robots). They can be found in three main
places:

- [Attachments](../../guides/02-attachments)
- [Robots](../../guides/01-robots)
- [OpModes](../../guides/05-opmodes)

### `VoltAction`

The `VoltAction` class inherits RoadRunner's `Action` class and represents an action in Volt.

The `VoltAction` class handles each state an action can go through.

### The Lifecycle of an Action

[Attachments](../../guides/02-attachments) define the most primitive actions that perform a single task using the
`LifecycleActionBuilder`.

The `LifecycleActionBuilder` builds a `LifecycleAction`. The lifecycle of a `LifecycleAction` consists of three main
phases:

1. **`init`**: Runs once when the `Action` is triggered
2. **`until`**: Runs continuously until the `Action` is complete
3. **`cleanup`**: Runs once before the `Action` completes

A `LifecycleAction` can also provide logic to execute after the action times out with `onTimeout`.

```kotlin
fun enable(target: Double = targetVelocity) =
    action(name = "Enable Flywheel") {
        init {
            // Runs once when the Action is triggered
            setVelocity(target)
        }

        until {
            // Runs continuously until the Action is complete
            // Has implicit access to a TelemetryPacket providing the put function:
            put("Left flywheel velocity", leftMotor.velocity)
            put("Right flywheel velocity", rightMotor.velocity)

            isAtSpeed // Returns true when the Action is complete
        }

        cleanup {
            // Runs once after the loop has completed
            // Not needed in this instance
        }

        onTimeout {
            // Runs once if the action times out
        }
    }
```

The [VoltActionBuilder](../03-volt-action-builder) can be used to build **new** actions from **existing** actions:

```kotlin
fun rampUp(target: Double = targetVelocity) =
    voltAction(name = "Ramp Up") {
        +enable(target / 4) // Enables at 1/4 of target
        +enable(target / 2) // After reaching 1/4 of target, enables at 1/2 of target
        +enable(target) // After reaching 1/2 of target, enables at target
    }
```

## Next Steps

- [Learn how to trigger Actions with Events](../02-events)
- [Learn more about the VoltActionBuilder](../03-volt-action-builder)
