package com.simobr.spotthechameleon.core.data.run

import com.simobr.spotthechameleon.core.domain.rng.SplitMix64
import com.simobr.spotthechameleon.core.domain.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A fresh seed for each Hunt run: the injected clock mixed through the pinned SplitMix64, plus a
 * counter so two runs in the same millisecond still differ. Boards then follow from the seed.
 */
@Singleton
class RunSeeds @Inject constructor(private val clock: Clock) {
    private var runs = 0L

    @Synchronized
    fun next(): Long = SplitMix64(clock.nowMs() + runs++).next()
}
