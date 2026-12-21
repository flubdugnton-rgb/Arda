package app.arda.home.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** Every size in Arda is written for a 1920 x 1080 screen, like tvOS's. */
const val DESIGN_WIDTH = 1920f

/** Pixels per design unit. A TV reports itself as only 960 dp wide, at 1080p and at 4K alike. */
fun designDensity(widthPx: Int): Float = widthPx / DESIGN_WIDTH

/** Makes dp and sp mean design units, on any TV. Wrap each window's content (a Dialog is a window of its own). */
@Composable
fun ArdaScreen(content: @Composable () -> Unit) {
    val metrics = LocalContext.current.resources.displayMetrics
    val density = Density(designDensity(maxOf(metrics.widthPixels, metrics.heightPixels)), LocalDensity.current.fontScale)
    CompositionLocalProvider(LocalDensity provides density, content = content)
}
