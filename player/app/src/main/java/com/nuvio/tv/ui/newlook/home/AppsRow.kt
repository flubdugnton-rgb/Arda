package com.nuvio.tv.ui.newlook.home

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.launcher.AppArt
import com.nuvio.tv.core.launcher.InstalledApp
import com.nuvio.tv.core.launcher.InstalledApps
import com.nuvio.tv.launcher.HomeSetupActivity
import com.nuvio.tv.ui.screens.home.HeroPreview
import com.nuvio.tv.ui.screens.home.ModernCarouselItem
import com.nuvio.tv.ui.screens.home.ModernPayload
import com.nuvio.tv.ui.util.asStable
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

internal const val APPS_ROW_KEY = "arda_apps"

/** The tile after the last app: Arda's own setup as the TV's home screen. */
internal const val SETUP_TILE = "arda:setup"

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AppsRowEntryPoint {
    fun installedApps(): InstalledApps
}

internal fun installedApps(context: Context): InstalledApps =
    EntryPointAccessors.fromApplication(context.applicationContext, AppsRowEntryPoint::class.java).installedApps()

internal fun appsRow(apps: List<InstalledApp>, title: String, setupTitle: String) = NewLookRow(
    key = APPS_ROW_KEY,
    title = title,
    kind = RowKind.APPS,
    items = (apps + InstalledApp(SETUP_TILE, setupTitle)).map { app ->
        ModernCarouselItem(
            key = "app_${app.pkg}",
            title = app.label,
            subtitle = null,
            imageUrl = null,
            heroPreview = HeroPreview(
                title = app.label, logo = null, description = null, contentTypeText = null, yearText = null,
                imdbText = null, genres = emptyList<String>().asStable(), poster = null, backdrop = null, imageUrl = null
            ),
            payload = ModernPayload.App(app.pkg)
        )
    }
)

/**
 * Home as the TV's home screen: Continue Watching (and upcoming episodes) under the hero, the collections, the apps,
 * then everything else. Within each group the rows keep the order set in Reorder home catalogs.
 */
internal fun List<NewLookRow>.asHomeScreen(apps: NewLookRow?): List<NewLookRow> {
    val (watching, others) = partition { it.kind == RowKind.WIDE }
    val (collections, rest) = others.partition { it.collection }
    return watching + collections + listOfNotNull(apps) + rest
}

internal fun openAppTile(context: Context, pkg: String) {
    val opened = if (pkg == SETUP_TILE) {
        runCatching { context.startActivity(Intent(context, HomeSetupActivity::class.java)) }.isSuccess
    } else {
        installedApps(context).open(context, pkg)
    }
    if (!opened) Toast.makeText(context, R.string.launcher_open_failed, Toast.LENGTH_SHORT).show()
}

@Composable
internal fun AppTile(
    item: ModernCarouselItem,
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier
) {
    val pkg = (item.payload as? ModernPayload.App)?.pkg ?: return
    NewLookCard(width, height, onClick, onLongClick, onFocusChanged, modifier) {
        AppArtwork(pkg, item.title, height)
    }
}

/** An app's TV banner, or its icon on a plain tile when it has none. */
@Composable
internal fun AppArtwork(pkg: String, label: String, height: Dp) {
    Box(Modifier.fillMaxSize().background(Color(0xFF2A2A2E)), contentAlignment = Alignment.Center) {
        if (pkg == SETUP_TILE) {
            Icon(Icons.Filled.Settings, contentDescription = label, tint = Color.White, modifier = Modifier.size(34.dp))
        } else {
            val context = LocalContext.current
            val apps = remember(context) { installedApps(context) }
            val revision by apps.revision.collectAsState()
            val art by produceState<AppArt?>(null, pkg, revision) { value = apps.artOf(pkg) }
            art?.let {
                Image(
                    bitmap = it.image,
                    contentDescription = label,
                    contentScale = ContentScale.Fit,
                    modifier = if (it.isBanner) Modifier.fillMaxSize() else Modifier.size(height * 0.62f)
                )
            }
        }
    }
}

/**
 * Calls [onReturn] when the TV gets a network after having had none. As the home screen, the app is up before the
 * Wi-Fi is, and nobody leaves and reopens it.
 */
@Composable
internal fun OnNetworkReturn(onReturn: () -> Unit) {
    val context = LocalContext.current
    val latest by rememberUpdatedState(onReturn)
    DisposableEffect(context) {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        var offline = manager?.activeNetwork == null
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                main.post {
                    if (offline) latest()
                    offline = false
                }
            }

            override fun onLost(network: Network) {
                main.post { offline = true }
            }
        }
        val registered = runCatching { manager?.registerDefaultNetworkCallback(callback) }.isSuccess
        onDispose {
            if (registered) runCatching { manager?.unregisterNetworkCallback(callback) }
            main.removeCallbacksAndMessages(null)
        }
    }
}

/** The time, at the top right of the hero: in the TV's own 12 or 24 hour format. */
@Composable
internal fun HomeClock(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val time by produceState("", context) {
        while (true) {
            val now = System.currentTimeMillis()
            value = android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(now))
            // Often enough to follow the clock being set or the time zone changing, as happens right after start-up.
            kotlinx.coroutines.delay(minOf(60_000 - now % 60_000, 10_000L))
        }
    }
    Text(
        text = time,
        color = Color.White,
        fontSize = 17.sp,
        fontWeight = FontWeight.Medium,
        style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.6f), blurRadius = 8f)),
        modifier = modifier
    )
}
