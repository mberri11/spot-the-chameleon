package com.simobr.spotthechameleon.debug

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.audio.AmbienceLevel
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.audio.Sfx
import com.simobr.spotthechameleon.core.data.settings.Settings
import com.simobr.spotthechameleon.core.data.settings.SettingsRepository
import com.simobr.spotthechameleon.core.designsystem.component.ButtonStyle
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonButton
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.haptics.Haptic
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Debug only: every sound through the real AudioController (so Sound + ringer gating apply),
 * ambience play / stop / duck, the Sound and Haptics switches (real Settings), the three haptics
 * and the current ringer mode.
 * adb shell am start -n com.simobr.spotthechameleon/.debug.SoundLabActivity
 */
@AndroidEntryPoint
class SoundLabActivity : ComponentActivity() {

    @Inject lateinit var audio: AudioController

    @Inject lateinit var haptics: Haptics

    @Inject lateinit var settings: SettingsRepository

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { ChameleonTheme { SoundLab() } }
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacksAndMessages(null)
        audio.setAmbience(AmbienceLevel.OFF)
    }

    /** 11: a tick each second in the last 3 s, the higher tick at 1 s. */
    private fun playCountdown() {
        handler.removeCallbacksAndMessages(null)
        listOf(Sfx.TICK, Sfx.TICK, Sfx.TICK_HIGH).forEachIndexed { i, sfx ->
            handler.postDelayed({ audio.play(sfx) }, i * SECOND_MS)
        }
    }

    @Composable
    private fun SoundLab() {
        val current by settings.settings.collectAsState(initial = Settings())
        val ringer by audio.ringer.collectAsState()
        val level by audio.ambienceLevel.collectAsState()
        val scope = rememberCoroutineScope()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(ChameleonTheme.spacing.screenMarginCards),
            verticalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s8),
        ) {
            item { Text(stringResource(R.string.lab_title), style = ChameleonTheme.type.title, color = ChameleonColors.Ink) }
            item {
                Text(
                    stringResource(R.string.lab_ringer, ringer.name, level.name),
                    style = ChameleonTheme.type.body,
                    color = ChameleonColors.Ink2,
                )
            }
            item {
                LabSwitch(stringResource(R.string.lab_sound), current.sound) { on -> scope.launch { settings.setSound(on) } }
            }
            item {
                LabSwitch(stringResource(R.string.lab_haptics), current.haptics) { on -> scope.launch { settings.setHaptics(on) } }
            }
            item { Text(stringResource(R.string.lab_sfx), style = ChameleonTheme.type.label, color = ChameleonColors.Ink) }
            items(Sfx.entries) { sfx ->
                LabButton(resources.getResourceEntryName(sfx.res)) { audio.play(sfx) }
            }
            item { LabButton(stringResource(R.string.lab_countdown)) { playCountdown() } }
            item { Text(stringResource(R.string.lab_ambience), style = ChameleonTheme.type.label, color = ChameleonColors.Ink) }
            item { LabButton(stringResource(R.string.lab_ambience_play)) { audio.setAmbience(AmbienceLevel.FULL) } }
            item { LabButton(stringResource(R.string.lab_ambience_duck)) { audio.setAmbience(AmbienceLevel.DUCKED) } }
            item { LabButton(stringResource(R.string.lab_ambience_stop)) { audio.setAmbience(AmbienceLevel.OFF) } }
            item { Text(stringResource(R.string.lab_haptics), style = ChameleonTheme.type.label, color = ChameleonColors.Ink) }
            items(Haptic.entries) { haptic -> LabButton(haptic.name) { haptics.perform(haptic) } }
        }
    }

    @Composable
    private fun LabButton(label: String, onClick: () -> Unit) {
        ChameleonButton(label, onClick, style = ButtonStyle.Outline, modifier = Modifier.fillMaxWidth())
    }

    @Composable
    private fun LabSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = ChameleonTheme.type.label, color = ChameleonColors.Ink, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }

    private companion object {
        const val SECOND_MS = 1_000L
    }
}
