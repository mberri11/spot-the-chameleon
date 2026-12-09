package com.simobr.spotthechameleon.core.designsystem.catalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme

/** Debug only: the components catalog on the phone. Not in release builds. */
class ComponentsCatalogActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            ChameleonTheme {
                ComponentsCatalog(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .safeDrawingPadding(),
                )
            }
        }
    }
}
