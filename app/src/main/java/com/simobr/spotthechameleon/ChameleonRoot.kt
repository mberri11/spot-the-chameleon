package com.simobr.spotthechameleon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme

/** App root: the theme over the app background (Surface). Navigation and screens arrive in P05. */
@Composable
fun ChameleonRoot(modifier: Modifier = Modifier) {
    ChameleonTheme {
        Box(modifier.fillMaxSize().background(ChameleonColors.Surface))
    }
}
