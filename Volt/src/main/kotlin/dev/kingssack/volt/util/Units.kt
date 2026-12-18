package dev.kingssack.volt.util

import com.qualcomm.robotcore.hardware.Servo

@JvmInline
value class Inches(val value: Double) : Comparable<Inches> {
    operator fun plus(other: Inches) = Inches(value + other.value)

    operator fun minus(other: Inches) = Inches(value - other.value)

    operator fun unaryMinus() = Inches(-value)

    operator fun times(scalar: Double) = Inches(value * scalar)

    operator fun div(scalar: Double) = Inches(value / scalar)

    operator fun div(other: Inches) = Inches(value / other.value)

    override fun compareTo(other: Inches) = value.compareTo(other.value)

    override fun toString() = "$value in"
}

val Double.inches: Inches
    get() = Inches(this)

@JvmInline
value class Radians(val value: Double) : Comparable<Radians> {
    operator fun plus(other: Radians) = Radians(value + other.value)

    operator fun minus(other: Radians) = Radians(value - other.value)

    operator fun unaryMinus() = Radians(-value)

    operator fun times(scalar: Double) = Radians(value * scalar)

    operator fun div(scalar: Double) = Radians(value / scalar)

    operator fun div(other: Radians) = Radians(value / other.value)

    override fun compareTo(other: Radians) = value.compareTo(other.value)

    override fun toString() = "$value rad"
}

fun Radians.toDegrees(): Degrees = Degrees(Math.toDegrees(this.value))

val Double.radians
    get() = Radians(this)
val Int.radians
    get() = Radians(toDouble())

@JvmInline
value class Degrees(val value: Double) : Comparable<Degrees> {
    operator fun plus(other: Degrees) = Degrees(value + other.value)

    operator fun minus(other: Degrees) = Degrees(value - other.value)

    operator fun unaryMinus() = Degrees(-value)

    operator fun times(scalar: Double) = Degrees(value * scalar)

    operator fun div(scalar: Double) = Degrees(value / scalar)

    operator fun div(other: Degrees) = Degrees(value / other.value)

    override fun compareTo(other: Degrees) = value.compareTo(other.value)

    override fun toString() = "$value°"
}

fun Degrees.toRadians(): Radians = Radians(Math.toRadians(this.value))

val Double.degrees
    get() = Degrees(this)
val Int.degrees
    get() = Degrees(toDouble())

@JvmInline
value class Power(val value: Double) : Comparable<Power> {
    init {
        require(value in -1.0..1.0) { "Power must be in range [-1.0, 1.0]" }
    }

    operator fun plus(other: Power) = Power(value + other.value)

    operator fun minus(other: Power) = Power(value - other.value)

    operator fun unaryMinus() = Power(-value)

    operator fun times(scalar: Double) = Power(value * scalar)

    override fun compareTo(other: Power) = value.compareTo(other.value)

    override fun toString() = "${value * 100.0}%"
}

val Double.power
    get() = Power(this)

@JvmInline
value class Ticks(val value: Int) : Comparable<Ticks> {
    operator fun plus(other: Ticks) = Ticks(value + other.value)

    operator fun minus(other: Ticks) = Ticks(value - other.value)

    operator fun unaryMinus() = Ticks(-value)

    operator fun times(scalar: Int) = Ticks(value * scalar)

    override fun compareTo(other: Ticks) = value.compareTo(other.value)

    override fun toString() = "$value ticks"
}

val Int.ticks: Ticks
    get() = Ticks(this)

@JvmInline
value class Voltage(val value: Double) : Comparable<Voltage> {
    operator fun plus(other: Voltage) = Voltage(value + other.value)

    operator fun minus(other: Voltage) = Voltage(value - other.value)

    operator fun unaryMinus() = Voltage(-value)

    operator fun times(other: Voltage) = Voltage(value * other.value)

    operator fun div(scalar: Double) = Voltage(value / scalar)

    operator fun div(other: Voltage) = Voltage(value / other.value)

    override fun compareTo(other: Voltage) = value.compareTo(other.value)

    override fun toString() = "$value V"
}

val Double.volts
    get() = Voltage(this)
val Int.volts
    get() = Voltage(toDouble())

@Deprecated(
    message = "Seconds is being replaced by Duration",
    replaceWith = ReplaceWith("value.seconds", "kotlin.time.Duration.Companion.seconds"),
    level = DeprecationLevel.WARNING,
)
@JvmInline
value class Seconds(val value: Double) {
    init {
        require(value >= 0.0) { "Seconds must be non-negative" }
    }
}

@Deprecated(
    message = "Seconds is being replaced by Duration",
    replaceWith = ReplaceWith("this.seconds", "kotlin.time.Duration.Companion.seconds"),
    level = DeprecationLevel.WARNING,
)
val Double.seconds: Seconds
    get() = Seconds(this)

@JvmInline
value class ServoPosition(val value: Double) {
    init {
        require(value in Servo.MIN_POSITION..Servo.MAX_POSITION) {
            "Position must be in range [${Servo.MIN_POSITION}, ${Servo.MAX_POSITION}]"
        }
    }
}

val Double.pos: ServoPosition
    get() = ServoPosition(this)
