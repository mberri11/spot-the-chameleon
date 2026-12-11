package com.simobr.spotthechameleon.core.data.time

import com.simobr.spotthechameleon.core.domain.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/** The device clock and time zone. The only place app code reads the system time. */
class SystemClock @Inject constructor() : Clock {
    override fun nowMs(): Long = System.currentTimeMillis()

    override fun today(): LocalDate = LocalDate.now()

    override fun localNow(): LocalDateTime = LocalDateTime.now()
}
