---
title: Volt Action Builder
---

> [Actions](../01-actions) are the core execution primitive in Volt that
> encapsulate all logic that controls your [Robot](../../guides/01-robots).

`VoltActionBuilder` is the DSL class for composing [actions](../01-actions) into sequences with timing, parallelism, and
control flow.
It is used by the `then` function in [autonomous modes](../../guides/06-autonomous-mode)
and [manual modes](../../guides/08-manual-mode)
and the `voltAction` function in other classes (usually [Robots](../../guides/01-robots)).

The builder collects actions into a list and produces a single `VoltAction` when built.

:::note

Every action added is automatically wrapped in a `TracedAction` for telemetry.
See [Action Tracing](../04-action-tracing) to learn more.

:::

## DSL Operators

### `+action` (unary plus)

Enqueues [actions](../01-actions) into the current sequence. [actions](../01-actions) run in the order they are added:

```kotlin "+"
+claw.open()
+claw.close()
```

### `wait(duration)`

Inserts a time delay between actions. The argument is
a [`Duration`](https://kotlinlang.org/docs/time-measurement.html#create-duration):

```kotlin {2}
+claw.open()
wait(0.5.seconds)
+claw.close()
```

### `parallel`

Runs all actions from the supplied `VoltActionBuilder` simultaneously.
Accepts an optional `name` for tracing that defaults to `"Parallel"` when not supplied.
The block completes when every child has finished:

```kotlin {1-4}
parallel(name = "Prepare to launch") {
    +drivetrain.followPath(line(initial, target).constant(target))
    +launcher.enable()
}
// runs after both actions are done
+classifier.releaseArtifact()
```

### `race`

Runs all actions from the supplied `VoltActionBuilder` simultaneously.
Accepts an optional `name` for tracing that defaults to `"Race"` when not supplied.
The block completes when one child has finished:

```kotlin {1-4}
race(name = "Go to target") {
    +drivetrain.followPath(line(initial, target).constant(target))
    wait(1.seconds)
}
// runs after either action is done
+drivetrain.hold(drivetrain.pose)
```

### `sequence`

Runs child actions from the supplied `VoltActionBuilder` one after another.
Accepts an optional `name` for tracing that defaults to `"Sequence"` when not supplied.
This is the explicit form of what the top-level builder does implicitly.
It can be used to run an action sequence in parallel with other actions:

```kotlin {3-7}
parallel(name = "Prepare to launch") {
    +drivetrain.followPath(line(initial, target).constant(target))
    sequence(name = "Prepare launcher") {
        +launcher.enable()
        wait(1.seconds)
        +pusher.push()
    }
}
```

### `instant`

Executes a block of code immediately as a one-shot action.
Accepts an optional `name` for tracing that defaults to `"Instant"` when not supplied.
Use it for state mutations, telemetry updates, or any synchronous side effect that does not need a loop:

```kotlin {1}
instant(name = "Set target velocity") { targetVelocity = 1500.0 }
```

### `lifecycle`

Creates an action using the `LifecycleActionBuilder`.
Accepts an optional `name` for tracing that defaults to `"Action"` when not supplied.

```kotlin
lifecycle(name = "Follow path") {
    init { follower.follow(path) }
    until { follower.atParametricEnd() }
}
```

:::note[Learn More]

To learn more about the `LifecycleActionBuilder` see [Actions](../01-actions).

:::

## From Simple to Complex

### Simple sequence

Two actions run back to back:

```kotlin
+claw.open()
+claw.close()
```

### Adding timing

Insert delays between actions:

```kotlin {2} {4}
+claw.open()
wait(0.5.seconds)
+arm.lower()
wait(0.3.seconds)
+claw.close()
```

### Parallel execution

Spin up the launcher while driving to `target`:

```kotlin
parallel(name = "Prepare to launch") {
    +drivetrain.followPath(line(initial, target).constant(target))
    +launcher.enable()
}
+pusher.push()
```

### Nested composition

A parallel block where one branch is itself a sequence:

```kotlin
parallel(name = "Move and launch") {
    +drivetrain.followPath(line(initial, target).constant(target))
    sequence(name = "Launch artifact") {
        +launcher.enable()
        wait(1.seconds)
        +classifier.releaseArtifact()
    }
}
parallel(name = "Disable launcher and leave") {
    +launcher.disable()
    +drivetrain.followPath(line(target, end).constant(end))
}
instant { blackboard["endPose"] = drivetrain.pose }
```

### Loops and control flow

Standard Kotlin control flow works inside the builder. The builder lambda is regular Kotlin code, only `+`, `wait`,
`parallel`, `race`, `sequence`, `instant`, and `lifecycle` interact with the action queue:

```kotlin "repeat(amount)"
repeat(amount) {
    +launcher.enable()
    +storage.release()
    wait(0.6.seconds)
    +storage.close()
    wait(0.4.seconds)
}
+launcher.disable()
```

## `voltAction` Function

While `VoltActionBuilder` is used internally by [Event](../02-events) bindings, you can also use it separately to
compose [Actions](../01-actions) from [Attachments](../../guides/02-attachments) into higher-level behaviors with the
`voltAction` function.

The `voltAction` function builds a `VoltAction` using `VoltActionBuilder`. The `voltAction` function accepts the
following parameters:

- `name: String`: the constructed `VoltAction`'s name
- `timeout: Duration?`: the maximum duration the constructed `VoltAction` is allowed to run before timing out, defaults
  to `null`
- `cancelOnPrematureEnd: Boolean`: how the sequence should handle skipped, timed out, interrupted, canceled, and failed
  children, defaults to `false`
- `tracer: ActionTracer`: the action tracer to trace the constructed `VoltAction`, defaults to `ActionTracer`

```kotlin
fun fireAllStoredArtifacts(targetVelocity: Double) =
    voltAction(name = "Fire all stored artifacts", cancelOnPrematureEnd = true) {
        +launcher.enable(targetVelocity)
        +classifier.releaseAllArtifacts()
        +launcher.disable()
    }
```

## Next Steps

- [Learn more about Actions](../01-actions)
- [Learn more about Action Tracing](../04-action-tracing)
- [Learn about the Volt Flow Editor](../05-volt-flow-editor)
