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
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.arda.home.data.TitleRef
import app.arda.home.ui.theme.ArdaMotion
import coil3.compose.AsyncImage

/** What the Top Shelf draws: a title's picture, an app's banner, or nothing. */
private sealed interface HeroArt {
    data class Picture(val url: String) : HeroArt
    data class App(val pkg: String) : HeroArt
    data object None : HeroArt
}

/** Full-bleed artwork of the focused item, slowly drifting, cross-fading as focus moves (tvOS Top Shelf). */
@Composable
fun TopShelf(
    hero: Hero,
    appBanner: suspend (String) -> ImageBitmap?,
    findTrailers: suspend (TitleRef) -> List<String>,
    modifier: Modifier = Modifier,
) {
    val drift = rememberInfiniteTransition(label = "drift")
    val zoom by drift.animateFloat(1f, 1.06f, infiniteRepeatable(tween(30_000, easing = LinearEasing), RepeatMode.Reverse), label = "zoom")
    val art: HeroArt = when {
        hero.image != null -> HeroArt.Picture(hero.image)
        hero.appPkg != null -> HeroArt.App(hero.appPkg)
        else -> HeroArt.None
    }

    Box(modifier.fillMaxSize().background(Color.Black)) {
        Crossfade(targetState = art, animationSpec = tween(ArdaMotion.HERO_CROSSFADE_MS), label = "hero") { slot ->
            val layer = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom }
            when (slot) {
                HeroArt.None -> Box(layer)
                is HeroArt.App -> {
                    // An app has no artwork of its own: show its banner large and soft, like tvOS does for apps
                    // without a Top Shelf. Drawn off the main thread.
                    val banner by produceState<ImageBitmap?>(null, slot.pkg) { value = appBanner(slot.pkg) }
                    banner?.let { Image(it, null, layer.blur(48.dp), contentScale = ContentScale.Crop, alpha = 0.55f) }
                }
                is HeroArt.Picture -> AsyncImage(model = slot.url, contentDescription = null, modifier = layer, contentScale = ContentScale.Crop)
            }
        }
        HeroTrailer(hero.trailer, findTrailers, Modifier.fillMaxSize())
        // Readability: darken the left and the bottom, where the logo, the rows and the dock sit.
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.7f), 0.55f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.9f))))
    }
}
