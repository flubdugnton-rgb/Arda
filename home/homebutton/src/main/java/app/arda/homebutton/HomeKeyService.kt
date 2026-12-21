package app.arda.homebutton

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Makes the remote's Home button open Arda. Kotlin port of beacon's Home button helper (MIT, antgash).
 *
 * Arda installs this as its own small app so Android doesn't treat it as a "restricted setting" (apps installed from a
 * file can't have their Accessibility switch turned on since Android 13). It only looks at the Home key and at which
 * app's window comes to the front; it never reads screen content.
 *
 * It also stands in for the screensaver picker Google TV doesn't have: when the remote has been left alone for the
 * TV's screensaver time and nothing is playing, it opens Arda's screensaver instead of Google's Ambient mode.
 */
class HomeKeyService : AccessibilityService() {

    private val main = Handler(Looper.getMainLooper())
    private val presses = HomePressDetector()
    private var lastInput = SystemClock.uptimeMillis()
    /** Arda's screensaver was already shown since the last key press: don't show it again until one. */
    private var shownThisIdle = false
    private var front = ""

    private val idleCheck = object : Runnable {
        override fun run() {
            main.removeCallbacks(this)
            val wait = screensaverDelay() - 5000 // a little before Ambient mode would start
            val idle = SystemClock.uptimeMillis() - lastInput
            if (idle >= wait) showScreensaver(overAmbient = false)
            main.postDelayed(this, (wait - idle).coerceIn(5000, 30000))
        }
    }

    /** Arda was updated: its old window is gone, so bring it back to the front. */
    private val replaced = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.data?.schemeSpecificPart == HomeTarget.PACKAGE) main.postDelayed({ goHome() }, 1500)
        }
    }

    /** The TV woke up: count idle time from now. */
    private val woke = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == Intent.ACTION_SCREEN_ON) touched()
        }
    }

    override fun onServiceConnected() {
        runCatching {
            registerReceiver(replaced, IntentFilter(Intent.ACTION_PACKAGE_REPLACED).apply { addDataScheme("package") })
        }
        runCatching {
            registerReceiver(woke, IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_DREAMING_STOPPED) })
        }
        main.postDelayed(idleCheck, 30000)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(replaced) }
        runCatching { unregisterReceiver(woke) }
        main.removeCallbacks(idleCheck)
        super.onDestroy()
    }

    override fun onKeyEvent(e: KeyEvent): Boolean {
        touched()
        if (e.keyCode != KeyEvent.KEYCODE_HOME) return false
        // With Arda gone or switched off, leave the Home button alone so the TV never gets stuck.
        if (!ardaUsable()) return false
        if (e.action == KeyEvent.ACTION_UP && !e.isCanceled) {
            when (presses.onHomeUp(e.downTime, e.eventTime)) {
                HomePressDetector.Action.OPEN_RECENTS -> if (!performGlobalAction(GLOBAL_ACTION_RECENTS)) goHome()
                HomePressDetector.Action.OPEN_HOME -> goHome()
            }
        }
        return true
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        if (e.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = e.packageName?.toString() ?: return
        val cls = e.className?.toString() ?: return
        if (!pkg.startsWith("android") && pkg != "com.android.systemui") front = if (cls.startsWith(".")) pkg + cls else cls
        // Google's Ambient mode got there first (its timer and ours differ a little): put Arda's over it.
        if (pkg == DREAMX) { showScreensaver(overAmbient = true); return }
        // The stock home *screen* itself (after a restart, or reached another way), not its other screens.
        if (STOCK_HOMES.any { (p, suffix) -> pkg == p && cls.endsWith(suffix) } && ardaUsable()) goHome()
    }

    override fun onInterrupt() = Unit

    private fun touched() {
        lastInput = SystemClock.uptimeMillis()
        shownThisIdle = false
        main.removeCallbacks(idleCheck)
        main.postDelayed(idleCheck, 5000)
    }

    /** The TV's "start Ambient mode after" time (the screen-off timeout); at least a minute. */
    private fun screensaverDelay(): Long {
        val t = runCatching { Settings.System.getLong(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT) }.getOrDefault(300000L)
        return maxOf(60000L, t)
    }

    /**
     * Opens Arda's screensaver unless: it's switched off in Arda, it was already shown since the last key press, the
     * screen is off, something is playing sound, or Arda's own screensaver is already on screen.
     */
    private fun showScreensaver(overAmbient: Boolean) {
        if (shownThisIdle || !ambientOn()) return
        if (front == HomeTarget.AMBIENT) { shownThisIdle = true; return }
        val pm = getSystemService(POWER_SERVICE) as? PowerManager
        if (pm != null && !pm.isInteractive) return
        val am = getSystemService(AUDIO_SERVICE) as? AudioManager
        if (am != null && am.isMusicActive) return
        shownThisIdle = true
        runCatching {
            startActivity(
                Intent().setClassName(HomeTarget.PACKAGE, HomeTarget.AMBIENT).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        (if (overAmbient) Intent.FLAG_ACTIVITY_CLEAR_TOP else 0)
                )
            )
        }
    }

    /**
     * Arda has a screensaver screen, it isn't switched off (Arda disables the component for Off), and this is a
     * Google TV whose screensaver is still Google's. Other Android TV devices pick Arda's real screensaver in their
     * own Settings, so the helper leaves them alone.
     */
    private fun ambientOn(): Boolean {
        if (!ardaUsable() || !googleAmbient()) return false
        return runCatching {
            packageManager.getActivityInfo(ComponentName(HomeTarget.PACKAGE, HomeTarget.AMBIENT), 0).enabled
        }.getOrDefault(false)
    }

    /** Google TV's Ambient mode is installed and (as far as can be read) still the chosen screensaver. */
    private fun googleAmbient(): Boolean {
        val st = runCatching { packageManager.getApplicationEnabledSetting(DREAMX) }.getOrNull() ?: return false
        if (st != PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && st != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return false
        val chosen = runCatching { Settings.Secure.getString(contentResolver, "screensaver_components") }.getOrNull()
        return chosen?.contains(HomeTarget.PACKAGE + "/") != true // Arda's own screensaver was set (adb): it runs itself
    }

    private fun ardaUsable(): Boolean = runCatching {
        val st = packageManager.getApplicationEnabledSetting(HomeTarget.PACKAGE)
        st == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT || st == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }.getOrDefault(false)

    private fun goHome() {
        runCatching {
            startActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                    .setClassName(HomeTarget.PACKAGE, HomeTarget.HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
        } // never crash; the stock home stays as a fallback
    }

    private companion object {
        const val DREAMX = "com.google.android.apps.tv.dreamx"
        val STOCK_HOMES = listOf(
            "com.google.android.tvlauncher" to "MainActivity",
            "com.google.android.apps.tv.launcherx" to "HomeActivity",
            "com.google.android.tungsten.setupwraith" to "HomeActivity",
        )
    }
}
