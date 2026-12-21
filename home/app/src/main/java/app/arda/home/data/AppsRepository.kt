package app.arda.home.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import app.arda.home.data.ProfilesRepository.Companion.inActiveProfile

/** Installed TV apps (Arda's own apps left out), their banners, and opening them. */
class AppsRepository(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val prefs = context.getSharedPreferences("dock", Context.MODE_PRIVATE)

    fun load(): List<TvApp> {
        val found = LinkedHashMap<String, TvApp>()
        for (category in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
            for (ri in pm.queryIntentActivities(intent, 0)) {
                val pkg = ri.activityInfo.packageName
                if (pkg in HIDDEN || pkg in found) continue
                found[pkg] = TvApp(pkg, ri.loadLabel(pm).toString())
            }
        }
        return DockOrder.arrange(found.values.toList(), pins(), DockOrder.SEED)
    }

    fun pins(): List<String> = prefs.getString("pins", "").orEmpty().split(',').filter { it.isNotBlank() }

    /** The app's TV banner, else its icon. */
    fun banner(pkg: String): Drawable? = runCatching {
        val ai = pm.getApplicationInfo(pkg, 0)
        pm.getApplicationBanner(ai) ?: pm.getApplicationIcon(ai)
    }.getOrNull()

    fun hasBanner(pkg: String): Boolean = runCatching { pm.getApplicationBanner(pkg) != null }.getOrDefault(false)

    fun launch(pkg: String): Boolean {
        val intent = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg) ?: return false
        return runCatching { context.startActivity(intent.inActiveProfile(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
    }

    private companion object {
        val HIDDEN = setOf("app.arda.home", "app.arda.homebutton")
    }
}
