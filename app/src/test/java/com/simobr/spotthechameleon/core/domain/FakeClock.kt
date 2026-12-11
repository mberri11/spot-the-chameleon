package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** A clock that stands still unless a test moves it. */
class FakeClock(var nowMs: Long, var today: LocalDate, var time: LocalTime = LocalTime.NOON) : Clock {
    override fun nowMs(): Long = nowMs

    override fun today(): LocalDate = today

    override fun localNow(): LocalDateTime = today.atTime(time)
}
