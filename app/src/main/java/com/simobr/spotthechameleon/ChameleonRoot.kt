package com.simobr.spotthechameleon

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** App root. Empty until the design system (P02) and navigation shell (P05) land. */
@Composable
fun ChameleonRoot(modifier: Modifier = Modifier) {
    MaterialTheme {
        Surface(modifier = modifier.fillMaxSize()) {}
    }
}
