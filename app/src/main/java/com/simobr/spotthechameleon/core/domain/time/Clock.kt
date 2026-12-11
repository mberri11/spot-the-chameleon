package com.simobr.spotthechameleon.core.domain.time

import java.time.LocalDate
import java.time.LocalDateTime

/** The only source of time for domain code. Tests pass a fixed clock; the app injects the system one. */
interface Clock {
    /** Wall-clock time, epoch milliseconds. */
    fun nowMs(): Long

    /** The device's current local date (days roll over at local midnight). */
    fun today(): LocalDate

    /** The device's local date and time (18 "Next hide in": the time to local midnight). */
    fun localNow(): LocalDateTime
}
