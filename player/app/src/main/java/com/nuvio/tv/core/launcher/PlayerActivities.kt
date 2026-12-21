package com.nuvio.tv.core.launcher

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import java.util.Collections
import java.util.WeakHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** This app's open screens, so a profile switch from the launcher can close them first. */
object PlayerActivities {
    private val open = Collections.newSetFromMap(WeakHashMap<Activity, Boolean>())

    fun onCreate(activity: Activity) = synchronized(open) { open.add(activity); Unit }
    fun onDestroy(activity: Activity) = synchronized(open) { open.remove(activity); Unit }

    fun closeOthers(activity: Activity) = snapshot().filter { it !== activity }.forEach { it.finish() }

    private fun snapshot(): List<Activity> = synchronized(open) { open.toList() }

    /**
     * Closes them and waits for them to be gone. They belong to the profile that was active: left alive, they would
     * save its progress and its Continue Watching into the next one. False when one is still there after [timeoutMs].
     */
    suspend fun closeAll(context: Context, timeoutMs: Long): Boolean {
        withContext(Dispatchers.Main) {
            snapshot().forEach { it.finishAndRemoveTask() }
            // Android may have ended the app but kept its task, to reopen it on the old profile's screen.
            context.getSystemService(ActivityManager::class.java)?.appTasks?.forEach { runCatching { it.finishAndRemoveTask() } }
        }
        return withTimeoutOrNull(timeoutMs) {
            while (snapshot().isNotEmpty()) delay(50)
            true
        } ?: false
    }
}
