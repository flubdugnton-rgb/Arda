package app.arda.home.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import app.arda.home.ui.theme.ArdaColors

/**
 * tvOS "Liquid Glass" stand-in that stays fast on TV boxes: a translucent fill plus a thin light edge. Real blur is
 * only used on the static hero backdrop, never on surfaces that move with focus.
 */
@Composable
fun GlassSurface(modifier: Modifier = Modifier, shape: Shape, content: @Composable () -> Unit) {
    Box(
        modifier
            .clip(shape)
            .background(ArdaColors.GlassFill, shape)
            .border(1.dp, ArdaColors.GlassStroke, shape),
    ) { content() }
}
