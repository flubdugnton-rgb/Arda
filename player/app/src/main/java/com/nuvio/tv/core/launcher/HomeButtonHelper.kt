package com.nuvio.tv.core.launcher

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import com.nuvio.tv.R
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

/**
 * Installs the Home button helper bundled in this app's assets through Android's own installer. Installed this way (not
 * from a file manager), its Accessibility switch isn't a "restricted setting" on Android 13+ and stays on.
 */
class HomeButtonHelper(private val context: Context) {
    private val pm = context.packageManager

    /** 0 in a build without the helper inside. Copies the APK out of the assets: not for the main thread. */
    fun bundledVersion(): Long = runCatching {
        val copy = File(context.cacheDir, ASSET)
        context.assets.open(ASSET).use { input -> copy.outputStream().use { input.copyTo(it) } }
        pm.getPackageArchiveInfo(copy.path, 0)?.version()
    }.getOrNull() ?: 0L

    fun installedVersion(): Long? = runCatching { pm.getPackageInfo(PACKAGE, 0).version() }.getOrNull()

    @Suppress("DEPRECATION")
    private fun PackageInfo.version(): Long = if (Build.VERSION.SDK_INT >= 28) longVersionCode else versionCode.toLong()

    fun isEnabled(): Boolean = installedVersion() != null &&
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            .orEmpty().split(':').any { it.startsWith("$PACKAGE/") }

    /** Starts the install; Android asks the person to confirm (see [ResultReceiver]). False if it couldn't start. */
    fun install(): Boolean = runCatching {
        val installer = pm.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            .apply { setAppPackageName(PACKAGE) }
        val id = installer.createSession(params)
        try {
            installer.openSession(id).use { session ->
                context.assets.open(ASSET).use { input ->
                    session.openWrite(ASSET, 0, -1).use { out ->
                        input.copyTo(out)
                        session.fsync(out)
                    }
                }
                val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
                val status = PendingIntent.getBroadcast(
                    context, id, Intent(context, ResultReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or mutable
                )
                session.commit(status.intentSender)
            }
        } catch (t: Throwable) {
            runCatching { installer.abandonSession(id) }
            throw t
        }
    }.isSuccess

    /** Android's installer reports here; when it needs the person's OK, show its confirmation screen. */
    class ResultReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
            if (status != PackageInstaller.STATUS_PENDING_USER_ACTION) {
                results.value++
                if (status != PackageInstaller.STATUS_SUCCESS && status != PackageInstaller.STATUS_FAILURE_ABORTED) {
                    Toast.makeText(context, R.string.launcher_install_failed, Toast.LENGTH_LONG).show()
                }
                return
            }
            @Suppress("DEPRECATION")
            val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
            runCatching { context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    companion object {
        /** Counts finished installs, whatever their outcome. */
        val results = MutableStateFlow(0)

        const val PACKAGE = "app.arda.homebutton"
        private const val ASSET = "homebutton.apk"

        fun shouldInstall(bundled: Long, installed: Long?): Boolean = bundled > 0 && (installed == null || installed < bundled)
    }
}
