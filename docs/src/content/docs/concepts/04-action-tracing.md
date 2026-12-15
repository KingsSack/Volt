---
title: Action Tracing
---

> [Actions](../01-actions) are the core execution primitive in Volt that
> encapsulate all logic that controls your [Robot](../../guides/01-robots).

By default, Volt traces all [actions](../01-actions) to make debugging actions easier.

```kotlin
Start then {
    +robot.drivetrain.followPath(line(start, end).constant(end)) // Action is traced as "Follow path to (end x, end y)"
    instant { blackboard["endPose"] = robot.drivetrain.pose } // Action is traced as "Instant"
}
```

## How Does Tracing Work?

The `VoltAction` class keeps track of:

1. When the [action](../01-actions) **starts**
2. When the [action](../01-actions) **ends**
3. The **duration** the [action](../01-actions) runs for

The class also takes a `name` that is used to keep the trace human-readable.

## `ActionTracer`

The `ActionTracer` traces every `VoltAction`, containing the [action](../01-actions) trace, a set of
running [actions](../01-actions), and a set of failed
[actions](../01-actions).

### Running Action Telemetry

The `writeTelemetry` function displays all running [actions](../01-actions) and their elapsed time in milliseconds.

An output might look like this:

```
=== Running Actions ===

[0] Action (202ms)
```

If there are no running [actions](../01-actions) the output will look like this:

```
=== Running Actions ===

None
```

If there are any failed actions, a section like this would appear:

```
=== Failed Actions ===

[0] Action - error
```

### Action Trace

The action trace lists the last 100 actions stored by the `ActionTracer`. It is automatically displayed
in [FTC Dashboard](https://acmerobotics.github.io/ftc-dashboard/).

An output might look like this:

```
action/0/Action 202ms
```

## Next Steps

- [Learn more about Actions](../01-actions)
- [Learn more about the VoltActionBuilder](../03-volt-action-builder)
