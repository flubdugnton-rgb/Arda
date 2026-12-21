package app.arda.home.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.arda.home.ui.theme.ArdaMotion
import coil3.compose.AsyncImage

/** Full-bleed artwork of the focused item, slowly drifting, cross-fading as focus moves (tvOS Top Shelf). */
@Composable
fun TopShelf(hero: Hero, appBanner: (String) -> androidx.compose.ui.graphics.ImageBitmap?, modifier: Modifier = Modifier) {
    val drift = rememberInfiniteTransition(label = "drift")
    val zoom by drift.animateFloat(1f, 1.06f, infiniteRepeatable(tween(30_000, easing = LinearEasing), RepeatMode.Reverse), label = "zoom")

    Box(modifier.fillMaxSize().background(Color.Black)) {
        Crossfade(targetState = hero.image ?: hero.appPkg, animationSpec = tween(ArdaMotion.HERO_CROSSFADE_MS), label = "hero") { key ->
            val layer = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom }
            when {
                key == null -> Box(layer)
                key == hero.appPkg -> {
                    // An app has no artwork of its own: show its banner large and soft, like tvOS does for apps
                    // without a Top Shelf.
                    val banner = remember(key) { appBanner(key) }
                    if (banner != null) Image(banner, null, layer.blur(48.dp), contentScale = ContentScale.Crop, alpha = 0.55f)
                }
                else -> AsyncImage(model = key, contentDescription = null, modifier = layer, contentScale = ContentScale.Crop)
            }
        }
        // Readability: darken the left and the bottom, where the logo, the rows and the dock sit.
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.7f), 0.55f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.9f))))
    }
}
