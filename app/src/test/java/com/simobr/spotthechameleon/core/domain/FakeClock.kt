package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.time.Clock
import java.time.LocalDate

/** A clock that stands still unless a test moves it. */
class FakeClock(var nowMs: Long, var today: LocalDate) : Clock {
    override fun nowMs(): Long = nowMs

    override fun today(): LocalDate = today
}
