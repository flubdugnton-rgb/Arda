package app.arda.home.ui.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.arda.home.R
import app.arda.home.data.CwItem
import app.arda.home.data.TvApp
import app.arda.home.ui.components.FocusCard
import app.arda.home.ui.components.GlassSurface
import app.arda.home.ui.theme.ArdaColors
import app.arda.home.ui.theme.ArdaShapes
import app.arda.home.ui.theme.ArdaType
import app.arda.home.ui.theme.FocusKind
import coil3.compose.AsyncImage

private val ROW_PADDING = PaddingValues(horizontal = 80.dp)

/** Continue Watching: 16:9 cards with a progress bar, newest from Arda Player first. */
@Composable
fun CwRow(
    items: List<CwItem>,
    listState: LazyListState,
    firstItem: FocusRequester,
    onFocus: (Int) -> Unit,
    onOpen: (CwItem) -> Unit,
) {
    Column {
        Text(stringResource(R.string.continue_watching), style = ArdaType.RowTitle, color = ArdaColors.Primary,
            modifier = Modifier.padding(start = 80.dp, bottom = 14.dp))
        LazyRow(
            state = listState,
            contentPadding = ROW_PADDING,
            horizontalArrangement = Arrangement.spacedBy(36.dp),
            modifier = Modifier.focusRestorer(),
        ) {
            itemsIndexed(items, key = { _, it -> it.pkg + "/" + it.title }) { i, item ->
                FocusCard(
                    kind = FocusKind.CARD,
                    onClick = { onOpen(item) },
                    onFocus = { onFocus(i) },
                    modifier = Modifier.size(420.dp, 236.dp).let { if (i == 0) it.focusRequester(firstItem) else it },
                ) {
                    Box(Modifier.fillMaxSize().background(Color(0xFF1C1C1E)), contentAlignment = Alignment.Center) {
                        Text(item.title, style = ArdaType.Caption, color = ArdaColors.Primary, maxLines = 2,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(16.dp))
                        AsyncImage(item.poster ?: item.backdrop, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                    item.progress?.let { ProgressBar(it, Modifier.align(Alignment.BottomCenter).padding(12.dp)) }
                }
            }
        }
    }
}

/** Shown in place of Continue Watching until Arda may read the TV's listings. */
@Composable
fun CwSetupCard(firstItem: FocusRequester, onFocus: () -> Unit, onOpen: () -> Unit) {
    FocusCard(
        kind = FocusKind.CARD,
        onClick = onOpen,
        onFocus = onFocus,
        modifier = Modifier.padding(start = 80.dp).size(760.dp, 180.dp).focusRequester(firstItem),
    ) {
        GlassSurface(Modifier.fillMaxSize(), ArdaShapes.Card) {
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text(stringResource(R.string.cw_setup_title), style = ArdaType.RowTitle, color = ArdaColors.Primary)
                Text(stringResource(R.string.cw_setup_body), style = ArdaType.Caption, color = ArdaColors.Secondary)
            }
        }
    }
}

@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(5.dp).background(ArdaColors.ProgressTrack, ArdaShapes.Pill)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(ArdaColors.Progress, ArdaShapes.Pill))
    }
}

/** The glass shelf of apps at the bottom, like tvOS's app row. */
@Composable
fun AppsDock(
    apps: List<TvApp>,
    listState: LazyListState,
    banner: suspend (String) -> ImageBitmap?,
    firstItem: FocusRequester,
    onFocus: (Int) -> Unit,
    onOpen: (TvApp) -> Unit,
) {
    GlassSurface(Modifier.fillMaxWidth().padding(horizontal = 48.dp), ArdaShapes.Dock) {
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            modifier = Modifier.focusRestorer(),
        ) {
            itemsIndexed(apps, key = { _, it -> it.pkg }) { i, app ->
                FocusCard(
                    kind = FocusKind.TILE,
                    onClick = { onOpen(app) },
                    onFocus = { onFocus(i) },
                    modifier = Modifier.size(240.dp, 144.dp).let { if (i == 0) it.focusRequester(firstItem) else it },
                ) {
                    val art by produceState<ImageBitmap?>(null, app.pkg, apps) { value = banner(app.pkg) }
                    Box(Modifier.fillMaxSize().background(Color(0xFF1C1C1E)), contentAlignment = Alignment.Center) {
                        val bmp = art
                        if (bmp != null) Image(bmp, app.label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        else Text(app.label, style = ArdaType.Caption, color = ArdaColors.Primary, maxLines = 2,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}

/** Draws a banner (centre-cropped to fill) or an icon ([fill] = false: centred at 60% of the height) into a bitmap. */
fun Drawable.toImageBitmap(width: Int, height: Int, fill: Boolean = true): ImageBitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val w = intrinsicWidth.takeIf { it > 0 } ?: width
    val h = intrinsicHeight.takeIf { it > 0 } ?: height
    // Centre-crop the drawable into the tile.
    val scale = if (fill) maxOf(width.toFloat() / w, height.toFloat() / h) else height * 0.6f / h
    val dw = (w * scale).toInt(); val dh = (h * scale).toInt()
    val left = (width - dw) / 2; val top = (height - dh) / 2
    setBounds(left, top, left + dw, top + dh)
    draw(canvas)
    return bmp.asImageBitmap()
}

@Composable
fun Gap(height: Int) = Spacer(Modifier.height(height.dp).width(1.dp))
