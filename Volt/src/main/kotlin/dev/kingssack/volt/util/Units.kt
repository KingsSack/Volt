package dev.kingssack.volt.util

import com.qualcomm.robotcore.hardware.Servo

@JvmInline value class Inches(val value: Double)

val Double.inches: Inches
    get() = Inches(this)

@JvmInline value class Radians(val value: Double)

val Double.radians: Radians
    get() = Radians(this)

fun Radians.toDegrees(): Degrees = Degrees(Math.toDegrees(this.value))

@JvmInline value class Degrees(val value: Double)

val Double.degrees: Degrees
    get() = Degrees(this)

fun Degrees.toRadians(): Radians = Radians(Math.toRadians(this.value))

@JvmInline
value class Power(val value: Double) {
    init {
        require(value in -1.0..1.0) { "Power must be in range [-1.0, 1.0]" }
    }
}

val Double.power: Power
    get() = Power(this)

@JvmInline value class Ticks(val value: Int)

val Int.ticks: Ticks
    get() = Ticks(this)

@JvmInline
value class Seconds(val value: Double) {
    init {
        require(value >= 0.0) { "Seconds must be non-negative" }
    }
}

val Double.seconds: Seconds
    get() = Seconds(this)

fun Seconds.toMillis(): Long = (value * 1_000).toLong()

fun Seconds.toNanos(): Long = (value * 1_000_000_000).toLong()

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

@JvmInline value class Voltage(val value: Double)

val Double.volts: Voltage
    get() = Voltage(this)
