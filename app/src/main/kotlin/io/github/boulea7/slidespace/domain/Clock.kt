package io.github.boulea7.slidespace.domain

/**
 * Injectable clock for the pure-Kotlin domain kernel (SPEC section 5.3 / 8.2).
 *
 * [nanoTime] is a monotonic high-resolution clock used for dwell segments and
 * ray/timing math; [currentTimeMillis] is wall-clock time used for persisted
 * timestamps. Production wiring provides the Android implementation in the
 * platform layer; tests provide a deterministic fake.
 *
 * This interface and every file in the `domain` package must stay free of
 * Android imports so the kernel runs on the plain JVM (locked by
 * DomainPurityTest).
 */
interface Clock {
    fun nanoTime(): Long
    fun currentTimeMillis(): Long
}
