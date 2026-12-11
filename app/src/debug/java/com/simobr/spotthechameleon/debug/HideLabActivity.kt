package com.simobr.spotthechameleon.debug

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.simobr.spotthechameleon.core.audio.AmbienceLevel
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.data.hide.HideBooks
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.hide.DailyStats
import com.simobr.spotthechameleon.core.haptics.Haptics
import com.simobr.spotthechameleon.feature.hide.state.HideIntroViewModel
import com.simobr.spotthechameleon.feature.hide.state.HideResultViewModel
import com.simobr.spotthechameleon.feature.hide.ui.HideIntroRoute
import com.simobr.spotthechameleon.feature.hide.ui.HideResultRoute
import com.simobr.spotthechameleon.feature.play.state.HidePlayViewModel
import com.simobr.spotthechameleon.feature.play.ui.HidePlayRoute
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import javax.inject.Inject

/**
 * Debug only: Today's Hide for any date — the real 16 → 17 → 18 (boards, timer, Squint, sounds,
 * haptics, share, sheet 15) on an in-memory book: real Progress, the ledger and the Field Guide are
 * never touched. "Today" is the given date; the lab starts with 14 crickets for Squint. Done / Back
 * on 18 starts the same date again; Back on 16 closes the lab.
 * Extras: date (YYYY-MM-DD, default today), day (Day number shown, default 1), streak (days played
 * up to the day before, default 0), hides (hides finished before, default 0: 2 → this one is the
 * 3rd and shows sheet 15 for the Leaf chameleon).
 *   adb shell am start -n com.simobr.spotthechameleon/.debug.HideLabActivity --es date 2026-11-29
 *   adb shell am start -n com.simobr.spotthechameleon/.debug.HideLabActivity --es date 2026-11-29 --ei day 41 --ei streak 5 --ei hides 2
 */
@AndroidEntryPoint
class HideLabActivity : ComponentActivity() {

    @Inject lateinit var audio: AudioController
    @Inject lateinit var haptics: Haptics
    @Inject lateinit var books: HideBooks

    private lateinit var date: LocalDate
    private lateinit var stats: DailyStats

    override fun onCreate(savedInstanceState: Bundle?) {
        val clear = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = clear, navigationBarStyle = clear)
        date = intent.getStringExtra(EXTRA_DATE)?.let(LocalDate::parse) ?: LocalDate.now()
        val streak = intent.getIntExtra(EXTRA_STREAK, 0)
        val day = intent.getIntExtra(EXTRA_DAY, 1).coerceAtLeast(1)
        stats = DailyStats(
            firstDate = if (day > 1) date.minusDays(day - 1L) else null,
            lastDate = if (streak > 0) date.minusDays(1) else null,
            lastScore = null,
            streak = streak,
            total = intent.getIntExtra(EXTRA_HIDES, 0),
        )
        // The hide screens' ViewModels read this key (activity extras are their saved-state defaults).
        intent.putExtra(HideBooks.ARG_LAB_DATE, date.toString())
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.setNavigationBarContrastEnforced(false)
        haptics.attach(window.decorView)
        if (savedInstanceState == null) books.openLab(date, stats)
        setContent {
            ChameleonTheme {
                var round by rememberSaveable { mutableIntStateOf(0) }
                var screen by rememberSaveable { mutableStateOf(Screen.INTRO) }
                LaunchedEffect(screen) { audio.setAmbience(if (screen == Screen.BOARD) AmbienceLevel.DUCKED else AmbienceLevel.FULL) }
                val again = {
                    books.openLab(date, stats)
                    round += 1
                    screen = Screen.INTRO
                }
                when (screen) {
                    Screen.INTRO -> {
                        BackHandler { finish() }
                        HideIntroRoute(
                            onBack = { finish() },
                            onPlay = { screen = Screen.BOARD },
                            onResult = { screen = Screen.RESULT },
                            viewModel = hiltViewModel<HideIntroViewModel>(key = "16-$round"),
                        )
                    }
                    Screen.BOARD -> {
                        val vm = hiltViewModel<HidePlayViewModel>(key = "17-$round")
                        HidePlayRoute(
                            onResult = { screen = Screen.RESULT },
                            // No sheet 21 in the lab: resume at once (the board stays covered otherwise).
                            onOpenCrickets = { vm.onResume() },
                            viewModel = vm,
                        )
                    }
                    Screen.RESULT -> {
                        BackHandler { again() }
                        HideResultRoute(onHome = again, viewModel = hiltViewModel<HideResultViewModel>(key = "18-$round"))
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        audio.setAmbience(AmbienceLevel.OFF)
    }

    private enum class Screen { INTRO, BOARD, RESULT }

    private companion object {
        const val EXTRA_DATE = "date"
        const val EXTRA_DAY = "day"
        const val EXTRA_STREAK = "streak"
        const val EXTRA_HIDES = "hides"
    }
}
