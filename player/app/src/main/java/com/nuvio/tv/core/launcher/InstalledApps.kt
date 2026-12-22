package com.nuvio.tv.core.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class InstalledApp(val pkg: String, val label: String)

/** A tile's picture. An app without a TV banner has only an icon, which mustn't be stretched over the tile. */
@Immutable
class AppArt(val image: ImageBitmap, val isBanner: Boolean)

/** The TV's apps, for Home's apps row: kept up to date as they come and go. */
@Singleton
class InstalledApps @Inject constructor(@ApplicationContext private val context: Context) {
    private val pm = context.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val _apps = MutableStateFlow<List<InstalledApp>?>(null)

    /** Null until first read. */
    val apps: StateFlow<List<InstalledApp>?> = _apps.asStateFlow()

    /** Bumped when an app changes, so a tile reads its picture again. */
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    private val art = LruCache<String, AppArt>(60)

    init {
        val changes = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                intent.data?.schemeSpecificPart?.let(art::remove)
                _revision.value++
                refresh()
            }
        }, changes, ContextCompat.RECEIVER_EXPORTED)
        refresh()
    }

    fun refresh() {
        scope.launch { runCatching { read() }.onSuccess { _apps.value = it }.onFailure { if (_apps.value == null) _apps.value = emptyList() } }
    }

    private fun read(): List<InstalledApp> {
        val found = listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER).flatMap { category ->
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0)
                .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        }
        return arrange(found, own = context.packageName)
    }

    suspend fun artOf(pkg: String): AppArt? = art.get(pkg) ?: withContext(Dispatchers.IO) {
        runCatching {
            val info = pm.getApplicationInfo(pkg, 0)
            val tvEntry = pm.getLeanbackLaunchIntentForPackage(pkg)?.component
            val banner = pm.getApplicationBanner(info) ?: tvEntry?.let { pm.getActivityBanner(it) }
            if (banner != null) AppArt(draw(banner, 480, 270), true) else AppArt(draw(pm.getApplicationIcon(info), 192, 192), false)
        }.getOrNull()?.also { art.put(pkg, it) }
    }

    private fun draw(drawable: Drawable, width: Int, height: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(Canvas(bitmap))
        return bitmap.asImageBitmap()
    }

    fun open(from: Context, pkg: String): Boolean {
        val intent = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg) ?: return false
        return runCatching { from.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }

    /** Android's own page for the app, where it can be uninstalled. */
    fun openDetails(from: Context, pkg: String): Boolean = runCatching {
        from.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.isSuccess

    companion object {
        private val FIRST = listOf(
            "com.google.android.youtube.tv", "com.netflix.ninja", "com.amazon.amazonvideo.livingroom",
            "com.disney.disneyplus", "com.wbd.stream", "com.globo.globotv", "com.spotify.tv.android"
        )
        /** Arda's helper, and the separate launcher this app replaced. */
        private val HIDDEN = setOf("app.arda.homebutton", "app.arda.home")

        /** Well-known TV apps first, then the rest A to Z. An app found twice keeps its first (TV) entry. */
        fun arrange(found: List<InstalledApp>, own: String): List<InstalledApp> =
            found.filter { it.pkg != own && it.pkg !in HIDDEN }.distinctBy { it.pkg }.sortedWith(
                compareBy<InstalledApp> { app -> FIRST.indexOf(app.pkg).let { if (it < 0) FIRST.size else it } }
                    .thenBy { it.label.lowercase() }
            )
    }
}
