package app.arda.home.setup

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import java.io.File

/**
 * Installs the Home button helper bundled in Arda's assets through Android's own installer. Installed this way (not
 * from a file manager), its Accessibility switch isn't a "restricted setting" on Android 13+ and stays on.
 */
class HelperInstaller(private val context: Context) {
    private val pm = context.packageManager

    private fun bundledApk(): File {
        val f = File(context.cacheDir, "homebutton.apk")
        context.assets.open(ASSET).use { input -> f.outputStream().use { input.copyTo(it) } }
        return f
    }

    /** Read once: it copies the APK out of the assets. */
    private val bundled: Long by lazy { readBundledVersion() }

    fun bundledVersion(): Long = bundled

    private fun readBundledVersion(): Long = runCatching {
        @Suppress("DEPRECATION")
        pm.getPackageArchiveInfo(bundledApk().path, 0)?.let { if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else it.versionCode.toLong() }
    }.getOrNull() ?: 0L

    fun installedVersion(): Long? = runCatching {
        val info = pm.getPackageInfo(PACKAGE, 0)
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
    }.getOrNull()

    fun needsInstall(): Boolean = HelperPolicy.shouldInstall(bundledVersion(), installedVersion())

    /** Starts the install; Android asks the person to confirm (see [ResultReceiver]). False if it couldn't start. */
    fun install(): Boolean = runCatching { startInstall() }.isSuccess

    private fun startInstall() {
        val installer = pm.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(PACKAGE) }
        val id = installer.createSession(params)
        try {
            installer.openSession(id).use { session ->
                context.assets.open(ASSET).use { input ->
                    session.openWrite("homebutton.apk", 0, -1).use { out -> input.copyTo(out); session.fsync(out) }
                }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                val status = PendingIntent.getBroadcast(context, id, Intent(context, ResultReceiver::class.java), flags)
                session.commit(status.intentSender)
            }
        } catch (t: Throwable) {
            runCatching { installer.abandonSession(id) }
            throw t
        }
    }

    fun isEnabled(): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        return enabled.split(':').any { it.startsWith("$PACKAGE/") }
    }

    fun openAccessibilitySettings() {
        runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** Android's installer reports here; when it needs the person's OK, show its confirmation screen. */
    class ResultReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1) == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                runCatching { context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
        }
    }

    companion object {
        const val PACKAGE = "app.arda.homebutton"
        private const val ASSET = "homebutton.apk"
        fun isInstalled(pm: PackageManager): Boolean = runCatching { pm.getPackageInfo(PACKAGE, 0); true }.getOrDefault(false)
    }
}
