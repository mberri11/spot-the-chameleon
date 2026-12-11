package com.simobr.spotthechameleon.debug

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.simobr.spotthechameleon.core.audio.AmbienceLevel
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.content.art
import com.simobr.spotthechameleon.core.domain.content.artOf
import com.simobr.spotthechameleon.core.haptics.Haptics
import com.simobr.spotthechameleon.feature.runover.state.NewSpeciesUi
import com.simobr.spotthechameleon.feature.runover.state.RunOverFeedback
import com.simobr.spotthechameleon.feature.runover.state.RunOverUiState
import com.simobr.spotthechameleon.feature.runover.ui.RunOverActions
import com.simobr.spotthechameleon.feature.runover.ui.RunOverScreen
import com.simobr.spotthechameleon.feature.runover.ui.EyeSharer
import com.simobr.spotthechameleon.feature.runover.ui.ShareRequest
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Debug only: 13 / 14 / 15 with the frames' fixed values (equipped panther; 15 = Parson's). The real
 * screen, motion, sounds and haptics; nothing is written (no bests, crickets, species or equip).
 * Hunt again / Home / Second chance replay the entry. Share renders the card and opens the Sharesheet.
 *   13:      adb shell am start -n com.simobr.spotthechameleon/.debug.RunOverLabActivity
 *   14:      adb shell am start -n com.simobr.spotthechameleon/.debug.RunOverLabActivity --ez best true
 *   13 + 15: adb shell am start -n com.simobr.spotthechameleon/.debug.RunOverLabActivity --ez species true
 *   14 + 15: adb shell am start -n com.simobr.spotthechameleon/.debug.RunOverLabActivity --ez best true --ez species true
 */
@AndroidEntryPoint
class RunOverLabActivity : ComponentActivity() {

    @Inject lateinit var audio: AudioController
    @Inject lateinit var haptics: Haptics
    @Inject lateinit var content: ContentRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        val clear = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = clear, navigationBarStyle = clear)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.setNavigationBarContrastEnforced(false)
        haptics.attach(window.decorView)
        val best = intent.getBooleanExtra(EXTRA_BEST, false)
        val withSpecies = intent.getBooleanExtra(EXTRA_SPECIES, false)
        val species = content.species
        val panther = species.artOf(PANTHER)
        val parsons = species.species.first { it.id == PARSONS }.let {
            NewSpeciesUi(it.id, it.name.orEmpty(), it.latin.orEmpty(), requireNotNull(it.art()), byHides = false, at = it.unlock.at)
        }
        val state = if (best) {
            RunOverUiState(true, 21, 20, 2.6f, 10, 19, 2.8f, levelImproved = true, eyeImproved = true, secondChance = false, equipped = panther)
        } else {
            RunOverUiState(false, 17, 16, 3.7f, 8, 19, 2.8f, levelImproved = false, eyeImproved = false, secondChance = true, equipped = panther)
        }
        setContent {
            ChameleonTheme {
                var run by remember { mutableIntStateOf(0) }
                var sheet by remember { mutableStateOf<NewSpeciesUi?>(null) }
                var share by remember { mutableStateOf<ShareRequest?>(null) }
                LaunchedEffect(run) { RunOverFeedback.entered(state.newBest, audio, haptics) }
                val replay = {
                    sheet = null
                    run += 1
                }
                val close = { sheet = null }
                val actions = RunOverActions(
                    onSecondChance = replay,
                    onShare = { share = ShareRequest(state.equipped, requireNotNull(state.eye), state.levelReached) },
                    onHuntAgain = replay,
                    onHome = replay,
                    onIntroDone = {
                        if (withSpecies) {
                            sheet = parsons
                            RunOverFeedback.sheet(audio, haptics)
                        }
                    },
                    onCricketsCounted = { RunOverFeedback.crickets(audio, haptics) },
                    onSheetLater = close,
                    onSheetEquip = close,
                )
                key(run) { RunOverScreen(state.copy(sheet = sheet), actions) }
                EyeSharer(share) { share = null }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        audio.setAmbience(AmbienceLevel.FULL)
    }

    override fun onStop() {
        super.onStop()
        audio.setAmbience(AmbienceLevel.OFF)
    }

    private companion object {
        const val EXTRA_BEST = "best"
        const val EXTRA_SPECIES = "species"
        const val PANTHER = "panther"
        const val PARSONS = "parsons"
    }
}
