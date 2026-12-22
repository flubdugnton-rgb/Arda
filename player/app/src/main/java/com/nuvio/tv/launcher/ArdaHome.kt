package com.nuvio.tv.launcher

import android.app.Activity
import com.nuvio.tv.MainActivity
import java.util.Collections
import java.util.WeakHashMap

/**
 * The app as the TV's home screen. An entry of its own, never switched off: the app icon's entries are swapped when
 * another icon is picked, which would make Android forget the chosen home screen.
 */
class ArdaHome : MainActivity()

/**
 * The app's open windows. Its icon, a link or a Continue Watching channel opens one beside the home screen's: left
 * alive after Home is pressed, it would hold its player and its profile's screens.
 */
object OpenWindows {
    private val open = Collections.newSetFromMap(WeakHashMap<Activity, Boolean>())

    fun add(window: Activity) = synchronized(open) { open.add(window); Unit }
    fun remove(window: Activity) = synchronized(open) { open.remove(window); Unit }
    fun homeIsOpen(): Boolean = synchronized(open) { open.any { it is ArdaHome && !it.isFinishing } }
    fun closeAllBut(window: Activity) =
        synchronized(open) { open.filter { it !== window } }.forEach { it.finishAndRemoveTask() }
}
