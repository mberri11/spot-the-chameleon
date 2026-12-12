package com.simobr.spotthechameleon.core.data.di

import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.time.SystemClock
import com.simobr.spotthechameleon.core.domain.ads.AdPolicy
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.hide.TodaysHide
import com.simobr.spotthechameleon.core.domain.tutorial.TutorialBoard
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import com.simobr.spotthechameleon.core.domain.run.RunReducer
import com.simobr.spotthechameleon.core.domain.time.Clock
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Wires the pure domain (no DI annotations there) to content and the system clock. */
@Module
@InstallIn(SingletonComponent::class)
abstract class DomainModule {

    @Binds
    abstract fun clock(impl: SystemClock): Clock

    companion object {
        @Provides
        @Singleton
        fun levelTable(content: ContentRepository): LevelTable = content.levelTable

        @Provides
        @Singleton
        fun boardGenerator(levels: LevelTable): BoardGenerator = BoardGenerator(levels)

        @Provides
        @Singleton
        fun todaysHide(generator: BoardGenerator): TodaysHide = TodaysHide(generator)

        @Provides
        @Singleton
        fun tutorialBoard(generator: BoardGenerator): TutorialBoard = TutorialBoard(generator)

        @Provides
        @Singleton
        fun runReducer(levels: LevelTable): RunReducer = RunReducer(levels)

        @Provides
        @Singleton
        fun adPolicy(clock: Clock): AdPolicy = AdPolicy(clock)
    }
}
