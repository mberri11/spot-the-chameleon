package com.simobr.spotthechameleon.debug

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.audio.AmbienceLevel
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.feature.play.state.PlayUiState
import com.simobr.spotthechameleon.feature.play.state.PlayViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import com.simobr.spotthechameleon.feature.play.ui.PlayRoute
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject

/**
 * Debug only: the real play screen from any level with a fixed seed, an "outline the chameleon"
 * toggle and an overlay with level, grid, ΔE × 100, channel, base and odd hex. Board 0 of seed S
 * at level L is make_board(SplitMix64(S), L) of tools/ref. A run over restarts the same level
 * and seed.
 * adb shell am start -n com.simobr.spotthechameleon/.debug.PlayLabActivity --ei level 12 --el seed 42
 */
@AndroidEntryPoint
class PlayLabActivity : ComponentActivity() {

    @Inject lateinit var audio: AudioController

    override fun onCreate(savedInstanceState: Bundle?) {
        val clear = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = clear, navigationBarStyle = clear)
        // Lab runs start anywhere with a fixed seed: never write bests, crickets or species.
        intent.putExtra(PlayViewModel.ARG_RECORD, false)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.setNavigationBarContrastEnforced(false)
        setContent {
            ChameleonTheme {
                var outline by rememberSaveable { mutableStateOf(false) }
                val vm: PlayViewModel = hiltViewModel()
                Box(Modifier.fillMaxSize()) {
                    PlayRoute(
                        modeName = R.string.mode_hunt,
                        onRunOver = { recreate() }, // the lab's runs are not recorded (ARG_RECORD)
                        // No sheet 21 in the lab: resume at once (the board stays covered otherwise).
                        onOpenCrickets = vm::onResume,
                        viewModel = vm,
                        drawOverBoard = if (outline) {
                            { tile ->
                                val odd = tile(vm.uiState.value.play.board.oddIndex)
                                drawRect(ChameleonColors.Tongue, odd.topLeft, odd.size, style = Stroke(OUTLINE.toPx()))
                            }
                        } else {
                            null
                        },
                        overlay = { state -> Overlay(state, outline) { outline = it } },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        audio.setAmbience(AmbienceLevel.DUCKED)
    }

    override fun onStop() {
        super.onStop()
        audio.setAmbience(AmbienceLevel.OFF)
    }

    @androidx.compose.runtime.Composable
    private fun Overlay(state: PlayUiState, outline: Boolean, onOutline: (Boolean) -> Unit) {
        val b = state.play.board
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                Modifier
                    .padding(bottom = PANEL_BOTTOM)
                    .fillMaxWidth()
                    .padding(horizontal = ChameleonTheme.spacing.screenMarginCards)
                    .background(ChameleonColors.Card)
                    .padding(ChameleonTheme.spacing.s8),
            ) {
                Text(
                    stringResource(
                        R.string.lab_play_info,
                        b.level,
                        b.grid,
                        b.grid,
                        String.format(Locale.US, "%.2f", b.deltaE100),
                        b.channel.name,
                        b.base,
                        b.odd,
                    ),
                    style = ChameleonTheme.type.caption,
                    color = ChameleonColors.Ink,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.lab_play_outline),
                        style = ChameleonTheme.type.caption,
                        color = ChameleonColors.Ink,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = outline, onCheckedChange = onOutline)
                }
            }
        }
    }

    private companion object {
        val OUTLINE = 3.dp

        /** Above the Squint row (bottom row 56 dp + 24 dp safe zone + a gap). */
        val PANEL_BOTTOM = 96.dp
    }
}
