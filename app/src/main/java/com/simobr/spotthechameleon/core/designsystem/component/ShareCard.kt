package com.simobr.spotthechameleon.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt

/**
 * "Share my eye" card, 360 × 640 dp (1080 × 1920 px at 3×). No design frame: it is put together
 * from kit parts in the Store 1 screenshot layout — Jungle background, a DynaPuff headline, the big
 * counter style outlined, the equipped chameleon on its branch with the tongue, a Leaf-tint line,
 * and the app icon + name + "on Google Play".
 */
@Composable
fun ShareCard(
    art: SpeciesArt,
    title: String,
    eye: String,
    reached: String,
    appName: String,
    store: String,
    modifier: Modifier = Modifier,
) {
    val sizes = ChameleonTheme.sizes
    val spacing = ChameleonTheme.spacing
    val type = ChameleonTheme.type
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(sizes.shareCardGap),
        // The fixed size comes first, so a caller's draw modifier (the offscreen record) sees 360 × 640.
        modifier = Modifier
            .requiredSize(sizes.shareCardWidth, sizes.shareCardHeight)
            .then(modifier)
            .background(ChameleonColors.Jungle)
            .padding(top = sizes.shareCardTop, bottom = sizes.shareCardTop, start = spacing.s16, end = spacing.s16),
    ) {
        Text(title, style = type.poster, color = ChameleonColors.Card, textAlign = TextAlign.Center)
        OutlinedNumber(eye)
        ChameleonArt(
            palette = art.palette(),
            pattern = art.chameleonPattern(),
            contentDescription = null,
            tongue = true,
            branch = true,
            modifier = Modifier.width(sizes.shareCardArt),
        )
        Text(reached, style = type.lead, color = ChameleonColors.LeafTint, textAlign = TextAlign.Center)
        Spacer(Modifier.weight(1f))
        ShareCardFooter(appName, store)
    }
}

/** A share card's footer on a dark background: the app icon, the app name, "on Google Play". */
@Composable
fun ShareCardFooter(appName: String, store: String, modifier: Modifier = Modifier) {
    val type = ChameleonTheme.type
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ChameleonTheme.spacing.s12),
        modifier = modifier,
    ) {
        AppIcon()
        Column {
            Text(appName, style = type.label, color = ChameleonColors.Card)
            Text(store, style = type.caption, color = ChameleonColors.LeafTint)
        }
    }
}

/** The big counter style, white with a Jungle-dark outline (stroke under the fill, so half shows). */
@Composable
private fun OutlinedNumber(text: String) {
    val style = ChameleonTheme.type.posterNumber
    val outline = ChameleonTheme.borders.focusRing
    Box(contentAlignment = Alignment.Center) {
        Text(text, style = style.copy(drawStyle = Stroke(width = with(LocalDensity.current) { (outline * 2).toPx() })), color = ChameleonColors.JungleDark)
        Text(text, style = style, color = ChameleonColors.Card)
    }
}

/** The launcher icon from its adaptive layers (108 dp art, 72 dp safe zone), rounded like a store icon. */
@Composable
private fun AppIcon() {
    val size = ChameleonTheme.sizes.shareCardIcon
    val layer = size * ADAPTIVE_FULL / ADAPTIVE_SAFE
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size).clip(ChameleonTheme.shapes.md)) {
        Image(ImageVector.vectorResource(R.drawable.ic_launcher_background), null, Modifier.requiredSize(layer))
        Image(ImageVector.vectorResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(layer))
    }
}

/** Adaptive icon geometry (Android): 108 dp layers, 72 dp visible. */
private const val ADAPTIVE_FULL = 108f
private const val ADAPTIVE_SAFE = 72f
